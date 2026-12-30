package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Telephony
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.db.FilterVerdict
import com.example.data.db.NotiCapRepository
import com.example.util.DeviceIntegration
import com.example.util.HealthCheckHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

class NotiCapListenerService : NotificationListenerService() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private lateinit var repository: NotiCapRepository

    override fun onCreate() {
        super.onCreate()
        repository = NotiCapRepository(applicationContext)
        runCatching { DeviceIntegration.createNotificationChannels(applicationContext) }
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        _isConnected.value = true
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        _isConnected.value = false
        runCatching { requestServiceRebind(applicationContext) }
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        try {
            handleNotificationPosted(sbn)
        } catch (t: Throwable) {
            Log.w(TAG, "Ignoring notification that could not be parsed safely", t)
        }
    }

    private fun handleNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        val pkg = sbn.packageName?.takeIf { it.isNotBlank() } ?: return
        val sbnKey = sbn.key?.takeIf { it.isNotBlank() } ?: "$pkg:${sbn.id}:${sbn.postTime}"
        val notification = sbn.notification ?: return
        val extras = runCatching { notification.extras }.getOrNull()

        // Intercept one-tap Health Check probe before skipping own package
        if (pkg == packageName && runCatching { extras?.getBoolean(EXTRA_HEALTH_PROBE, false) }.getOrDefault(false) == true) {
            val sentAt = runCatching { extras?.getLong(EXTRA_HEALTH_SENT_AT_MS, sbn.postTime) }.getOrNull() ?: sbn.postTime
            val latencyMs = (System.currentTimeMillis() - sentAt).coerceAtLeast(1L)
            runCatching { cancelNotification(sbnKey) }
            HealthCheckHelper.notifyProbeReceived(latencyMs)
            scope.launch {
                runCatching { repository.preferences.update { it.setLastProbeLatencyMs(latencyMs) } }
            }
            return
        }

        if (pkg == packageName) return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val isCallOrAlarm = notification.category == Notification.CATEGORY_CALL ||
            notification.category == Notification.CATEGORY_ALARM
        if (sbn.isOngoing && !isCallOrAlarm) return

        val conversationTitle = safeCharSeq(extras, Notification.EXTRA_CONVERSATION_TITLE)
        val rawTitle = safeCharSeq(extras, Notification.EXTRA_TITLE)
        val subText = safeCharSeq(extras, Notification.EXTRA_SUB_TEXT)
        val sender = rawTitle?.takeIf { it.isNotEmpty() }
            ?: conversationTitle?.takeIf { it.isNotEmpty() }
            ?: "Notification"
        val channelTag = conversationTitle?.takeIf { it.isNotEmpty() }
            ?: subText?.takeIf { it.isNotEmpty() }
            ?: ""

        val messagesText = runCatching { extractMessagingStyleText(extras) }.getOrNull()
        val textLines = runCatching {
            extras?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)
                ?.mapNotNull { it?.toString()?.trim()?.takeIf(String::isNotEmpty) }
                ?.takeLast(4)
                ?.joinToString("\n")
                ?.takeIf { it.isNotEmpty() }
        }.getOrNull()
        val rawText = (
            messagesText
                ?: safeCharSeq(extras, Notification.EXTRA_BIG_TEXT)
                ?: safeCharSeq(extras, Notification.EXTRA_TEXT)
                ?: textLines
                ?: subText
                ?: ""
            ).take(600)

        val bestIntent = runCatching { extractBestPendingIntent(notification) }.getOrNull()
        if (bestIntent != null) {
            cachePendingIntent(sbnKey = sbnKey, packageName = pkg, sender = sender, pi = bestIntent)
        }

        val contentHash = "$sender|$channelTag|$rawText".hashCode()
        synchronized(lastPostedHashByKey) {
            val prev = lastPostedHashByKey[sbnKey]
            if (prev == contentHash) {
                scope.launch {
                    runCatching {
                        val p = repository.preferences.getOnce()
                        repository.preferences.update { ed ->
                            ed.setEngineCounters(
                                dateKey = p.usageDateKey,
                                dup = p.duplicatesSuppressedToday + 1,
                                bursts = p.burstsCoalescedToday,
                                otp = p.otpFailOpensToday,
                            )
                        }
                    }
                }
                return
            }
            lastPostedHashByKey[sbnKey] = contentHash
        }

        val cat = notification.category
        val postTime = sbn.postTime
        val isSensitiveRedacted = isLikelySensitiveRedacted(notification, sender, rawText)
        val isDefaultSmsApp = isDefaultSmsPackage(applicationContext, pkg)

        scope.launch {
            runCatching {
                val decision = repository.evaluateIncomingNotification(
                    sbnKey = sbnKey,
                    packageName = pkg,
                    sender = sender,
                    preview = rawText.ifBlank {
                        if (isSensitiveRedacted) "Protected sensitive alert" else "New alert"
                    },
                    category = cat,
                    timestampMs = postTime,
                    isSensitiveRedacted = isSensitiveRedacted,
                    isDefaultSmsApp = isDefaultSmsApp,
                    channelTag = channelTag,
                )

                if (bestIntent != null && decision.heldEventId > 0L) {
                    synchronized(pendingIntentsByEventId) {
                        pendingIntentsByEventId[decision.heldEventId] = bestIntent
                    }
                }

                when (decision.verdict) {
                    FilterVerdict.ALLOW, FilterVerdict.EXCEPTION -> Unit
                    FilterVerdict.HOLD -> cancelNotificationWithRetry(sbnKey)
                    FilterVerdict.DISMISS -> {
                        removeCachedIntent(decision.heldEventId, sbnKey, pkg, sender)
                        cancelNotificationWithRetry(sbnKey)
                    }
                    FilterVerdict.BUNDLE -> {
                        cancelNotificationWithRetry(sbnKey)
                        if (decision.bundledCount >= 2 &&
                            DeviceIntegration.isPostNotificationsGranted(applicationContext)
                        ) {
                            postQuietDigestNotification(pkg, decision.appName, decision.bundledCount)
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Notification evaluation failed safely; leaving alert visible", err)
            }
        }
    }

    private fun safeCharSeq(extras: Bundle?, key: String): String? {
        extras ?: return null
        return runCatching { extras.getCharSequence(key)?.toString()?.trim() }.getOrNull()
    }

    private fun extractBestPendingIntent(notification: Notification): PendingIntent? {
        notification.contentIntent?.let { return it }
        notification.actions?.firstOrNull { it?.actionIntent != null }?.actionIntent?.let { return it }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notification.bubbleMetadata?.intent?.let { return it }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun extractMessagingStyleText(extras: Bundle?): String? {
        extras ?: return null
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) return null
        val parcelables = extras.getParcelableArray(Notification.EXTRA_MESSAGES) ?: return null
        val lines = parcelables.mapNotNull { item ->
            val bundle = item as? Bundle ?: return@mapNotNull null
            val msgText = bundle.getCharSequence("text")?.toString()?.trim().orEmpty()
            if (msgText.isEmpty()) return@mapNotNull null
            val senderName = bundle.getCharSequence("sender")?.toString()?.trim()
            if (!senderName.isNullOrEmpty()) "$senderName: $msgText" else msgText
        }
        return lines.takeLast(3).joinToString("\n").takeIf { it.isNotBlank() }
    }

    private fun isLikelySensitiveRedacted(
        notification: Notification,
        title: String,
        rawText: String,
    ): Boolean {
        val combined = "$title $rawText".lowercase(Locale.US)
        if (combined.contains("sensitive notification") ||
            combined.contains("content hidden") ||
            combined.contains("hidden content") ||
            combined.contains("protected content")
        ) {
            return true
        }
        val isAndroid15Plus = Build.VERSION.SDK_INT >= 35
        val isMessageOrSystem = notification.category == Notification.CATEGORY_MESSAGE ||
            notification.category == Notification.CATEGORY_EMAIL ||
            notification.category == Notification.CATEGORY_SYSTEM
        return isAndroid15Plus &&
            rawText.isBlank() &&
            isMessageOrSystem &&
            notification.visibility == Notification.VISIBILITY_PRIVATE
    }

    private fun isDefaultSmsPackage(context: Context, packageName: String): Boolean =
        runCatching { Telephony.Sms.getDefaultSmsPackage(context) == packageName }
            .getOrDefault(false)

    override fun onNotificationRemoved(
        sbn: StatusBarNotification?,
        rankingMap: RankingMap?,
        reason: Int,
    ) {
        try {
            sbn ?: return
            val pkg = sbn.packageName?.takeIf { it.isNotBlank() } ?: return
            if (pkg == packageName) return
            val sbnKey = sbn.key ?: return

            synchronized(lastPostedHashByKey) { lastPostedHashByKey.remove(sbnKey) }
            val canceledByUs = synchronized(recentlyCanceledKeys) { recentlyCanceledKeys.remove(sbnKey) != null }
            if (canceledByUs) return

            scope.launch {
                runCatching {
                    when (reason) {
                        REASON_CLICK -> repository.recordUserSignal(pkg, openedDelta = 1)
                        REASON_CANCEL -> repository.recordUserSignal(pkg, dismissedDelta = 1)
                        REASON_TIMEOUT -> repository.recordUserSignal(pkg, ignoredDelta = 1)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Ignoring error in onNotificationRemoved", t)
        }
    }

    private suspend fun cancelNotificationWithRetry(key: String) {
        synchronized(recentlyCanceledKeys) { recentlyCanceledKeys[key] = System.currentTimeMillis() }
        runCatching { cancelNotification(key) }
        delay(80L)
        val stillActive = runCatching {
            activeNotifications?.any { it?.key == key } == true
        }.getOrDefault(false)
        if (stillActive) {
            synchronized(recentlyCanceledKeys) { recentlyCanceledKeys[key] = System.currentTimeMillis() }
            runCatching { cancelNotification(key) }
        }
    }

    private fun postQuietDigestNotification(pkg: String, appName: String, count: Int) {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            pkg.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notif = NotificationCompat.Builder(this, DeviceIntegration.DIGEST_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_noticap_stat)
            .setContentTitle("$appName · $count held alerts")
            .setContentText("Tap to review quietly in NotiCap Lite")
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        runCatching {
            NotificationManagerCompat.from(this).notify(pkg.hashCode(), notif)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    companion object {
        private const val TAG = "NotiCapListener"
        const val EXTRA_HEALTH_PROBE = "com.example.NOTICAP_HEALTH_PROBE"
        const val EXTRA_HEALTH_SENT_AT_MS = "com.example.NOTICAP_HEALTH_SENT_AT_MS"
        private val _isConnected = MutableStateFlow(false)
        val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

        private val pendingIntentsBySbnKey = object : LinkedHashMap<String, PendingIntent>(120, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?): Boolean =
                size > 100
        }
        private val pendingIntentsByThread = object : LinkedHashMap<String, PendingIntent>(120, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, PendingIntent>?): Boolean =
                size > 100
        }
        private val pendingIntentsByEventId = object : LinkedHashMap<Long, PendingIntent>(120, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Long, PendingIntent>?): Boolean =
                size > 100
        }
        private val lastPostedHashByKey = object : LinkedHashMap<String, Int>(120, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Int>?): Boolean =
                size > 100
        }
        private val recentlyCanceledKeys = object : LinkedHashMap<String, Long>(100, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Long>?): Boolean =
                size > 80
        }

        private fun threadKey(packageName: String, sender: String): String =
            "${packageName.trim()}|${sender.trim()}"

        private fun cachePendingIntent(sbnKey: String, packageName: String, sender: String, pi: PendingIntent) {
            synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey[sbnKey] = pi }
            synchronized(pendingIntentsByThread) { pendingIntentsByThread[threadKey(packageName, sender)] = pi }
        }

        fun getCachedIntent(
            eventId: Long? = null,
            sbnKey: String = "",
            packageName: String = "",
            sender: String = "",
        ): PendingIntent? {
            if (eventId != null && eventId > 0L) {
                synchronized(pendingIntentsByEventId) { pendingIntentsByEventId[eventId] }?.let { return it }
            }
            if (sbnKey.isNotBlank()) {
                synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey[sbnKey] }?.let { return it }
            }
            if (packageName.isNotBlank() && sender.isNotBlank()) {
                synchronized(pendingIntentsByThread) {
                    pendingIntentsByThread[threadKey(packageName, sender)]
                }?.let { return it }
            }
            return null
        }

        fun removeCachedIntent(
            eventId: Long? = null,
            sbnKey: String = "",
            packageName: String = "",
            sender: String = "",
        ) {
            if (eventId != null && eventId > 0L) {
                synchronized(pendingIntentsByEventId) { pendingIntentsByEventId.remove(eventId) }
            }
            if (sbnKey.isNotBlank()) {
                synchronized(pendingIntentsBySbnKey) { pendingIntentsBySbnKey.remove(sbnKey) }
            }
            if (packageName.isNotBlank() && sender.isNotBlank()) {
                synchronized(pendingIntentsByThread) {
                    pendingIntentsByThread.remove(threadKey(packageName, sender))
                }
            }
        }

        fun requestServiceRebind(context: Context): Boolean {
            val component = ComponentName(context, NotiCapListenerService::class.java)
            runCatching {
                val pm = context.packageManager
                if (pm.getComponentEnabledSetting(component) == PackageManager.COMPONENT_ENABLED_STATE_DISABLED) {
                    pm.setComponentEnabledSetting(
                        component,
                        PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                        PackageManager.DONT_KILL_APP,
                    )
                }
            }
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(component)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
        }

        fun forceRestartListener(context: Context): Boolean {
            val appCtx = context.applicationContext
            val component = ComponentName(appCtx, NotiCapListenerService::class.java)
            val toggled = runCatching {
                val pm = appCtx.packageManager
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                    PackageManager.DONT_KILL_APP,
                )
                pm.setComponentEnabledSetting(
                    component,
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
                true
            }.getOrDefault(false)
            val rebound = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching {
                    requestRebind(component)
                    true
                }.getOrDefault(false)
            } else {
                false
            }
            return toggled || rebound
        }
    }
}
