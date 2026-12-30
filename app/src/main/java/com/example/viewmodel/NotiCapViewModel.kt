package com.example.viewmodel

import android.app.Application
import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActiveBanner
import com.example.data.AppAlertStat
import com.example.data.AppCategory
import com.example.data.AppMode
import com.example.data.AppsFilter
import com.example.data.AutoSignals
import com.example.data.CapPreset
import com.example.data.CapPreviewSummary
import com.example.data.ChannelCap
import com.example.data.ConfidenceLevel
import com.example.data.DailyStat
import com.example.data.DemoNotifType
import com.example.data.HeldNotification
import com.example.data.HyperOsProfile
import com.example.data.KeepAliveChecklist
import com.example.data.LimitWindow
import com.example.data.MainTab
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.data.OverflowAction
import com.example.data.QuietSchedule
import com.example.data.StatsRange
import com.example.data.SuggestionState
import com.example.data.ToastMessage
import com.example.data.db.AppRuleEntity
import com.example.data.db.ChannelCapEntity
import com.example.data.db.FilterVerdict
import com.example.data.db.NotiCapRepository
import com.example.data.db.NotificationEventEntity
import com.example.data.db.StoredPreferences
import com.example.data.widget.CustomWidgetSpec
import com.example.data.widget.WidgetLiveSnapshot
import com.example.data.widget.WidgetShape
import com.example.data.widget.WidgetStateStore
import com.example.service.NotiCapListenerService
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.DeviceIntegration
import com.example.util.HealthCheckHelper
import com.example.util.NotiCapSoundPlayer
import com.example.util.UiSound
import com.example.widget.NotiCapWidgetUpdater
import com.example.widget.WidgetPinHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class NotiCapViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = NotiCapRepository(appContext)

    private val _uiState = MutableStateFlow(NotiCapUiState())
    val uiState: StateFlow<NotiCapUiState> = _uiState.asStateFlow()

    private var focusJob: Job? = null
    private var bannerJob: Job? = null
    private var toastJob: Job? = null
    private var testSeq = 1

    private val timeFormatter = SimpleDateFormat("HH:mm", Locale.getDefault())
    private val dayFormatter = SimpleDateFormat("EEE", Locale.getDefault())

    @Volatile private var cachedListenerPerm = false
    @Volatile private var cachedPostNotifPerm = false
    @Volatile private var cachedBatteryOk = false

    init {
        runCatching { DeviceIntegration.createNotificationChannels(appContext) }
        refreshDevicePermissions()
        viewModelScope.launch(Dispatchers.IO) {
            val thirtyDaysAgo = System.currentTimeMillis() - 30L * 24L * 3_600_000L
            runCatching { repository.dao.pruneOldEvents(thirtyDaysAgo) }
            runCatching { repository.syncInstalledApps() }
        }
        observePersistedState()
        observeChannelCaps()
    }

    private fun observeChannelCaps() {
        viewModelScope.launch {
            repository.channelCapsFlow.collect { entities ->
                val mapped = entities.map { entity ->
                    ChannelCap(
                        id = entity.id,
                        packageName = entity.packageName,
                        channelName = entity.channelName,
                        limitCount = entity.limitCount,
                        window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY,
                        mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
                    )
                }
                _uiState.update { it.copy(channelCaps = mapped) }
            }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observePersistedState() {
        val sevenDaysAgo = System.currentTimeMillis() - 7L * 24L * 3_600_000L
        viewModelScope.launch {
            combine(
                repository.preferences.prefsFlow,
                repository.rulesFlow,
                repository.heldEventsFlow.debounce(80L),
                repository.dao.observeEventsSince(sevenDaysAgo).debounce(80L),
                NotiCapListenerService.isConnected,
            ) { prefs, rules, heldEvents, recentEvents, listenerConnected ->
                Quint(prefs, rules, heldEvents, recentEvents, listenerConnected)
            }.map { (prefs, rules, heldEvents, recentEvents, listenerConnected) ->
                val now = System.currentTimeMillis()
                val todayStart = repository.startOfTodayMillis(now)
                val weekStart = repository.windowStartMillis(LimitWindow.WEEK, now)
                val eventsByPkg = recentEvents.groupBy { it.packageName }

                val mappedApps = rules.map { entity ->
                    mapEntityToApp(entity, eventsByPkg[entity.packageName].orEmpty(), todayStart, now)
                }
                val mappedHeld = heldEvents.map { ev ->
                    val minsAgo = ((now - ev.timestampMs) / 60_000L).toInt().coerceAtLeast(0)
                    val dupTimestamps = ev.duplicateTimestampsCsv
                        .split(',')
                        .mapNotNull { it.trim().toLongOrNull() }
                        .ifEmpty { listOf(ev.timestampMs) }
                    HeldNotification(
                        id = ev.id.toString(),
                        appId = ev.packageName,
                        sender = ev.sender,
                        preview = ev.preview,
                        minutesAgo = minsAgo,
                        bundledCount = ev.bundledCount,
                        timestampLabel = synchronized(timeFormatter) { timeFormatter.format(Date(ev.timestampMs)) },
                        timestampMs = ev.timestampMs,
                        sbnKey = ev.sbnKey,
                        holdReason = ev.holdReason,
                        isPinned = ev.isPinned,
                        isRead = ev.isRead,
                        snoozedUntilMs = ev.snoozedUntilMs,
                        duplicateCount = ev.duplicateCount,
                        duplicateTimestamps = dupTimestamps,
                        channelTag = ev.channelTag,
                    )
                }
                val exactHeldToday = runCatching { repository.dao.getHeldCountSinceOnce(todayStart) }.getOrDefault(0)
                val exactAllowedToday = runCatching { repository.dao.getAllowedCountSinceOnce(todayStart) }.getOrDefault(0)
                val exactHeldWeek = runCatching { repository.dao.getHeldCountSinceOnce(weekStart) }.getOrDefault(0)
                val heldInboxCount = heldEvents.size
                val remainingFocus = ((prefs.focusEndTimeMs - now) / 1000L).toInt().coerceAtLeast(0)

                val dailyStats = computeSevenDayStats(recentEvents, now)
                val appStatsToday = computeAppStats(recentEvents.filter { it.timestampMs >= todayStart }, mappedApps)
                val appStatsWeek = computeAppStats(recentEvents, mappedApps)

                ComputedSnapshot(
                    prefs = prefs,
                    listenerConnected = listenerConnected,
                    apps = mappedApps,
                    held = mappedHeld,
                    exactHeldToday = exactHeldToday,
                    exactAllowedToday = exactAllowedToday,
                    exactHeldWeek = exactHeldWeek,
                    heldInboxCount = heldInboxCount,
                    remainingFocus = remainingFocus,
                    dailyStats = dailyStats,
                    appStatsToday = appStatsToday,
                    appStatsWeek = appStatsWeek,
                )
            }.flowOn(Dispatchers.Default)
                .collect { snap ->
                    val prefs = snap.prefs
                    _uiState.update { current ->
                        current.copy(
                            showOnboarding = !prefs.onboardingDone,
                            onboardingStep = prefs.onboardingStep,
                            masterEnabled = prefs.masterEnabled,
                            serviceRunning = cachedListenerPerm && snap.listenerConnected,
                            listenerPermissionGranted = cachedListenerPerm,
                            postNotifPermissionGranted = cachedPostNotifPerm,
                            batteryUnrestricted = cachedBatteryOk,
                            focusSecondsRemaining = snap.remainingFocus,
                            focusDurationMinutes = if (snap.remainingFocus > 0) prefs.focusDurationMinutes else 0,
                            globalDefaultLimit = prefs.globalDefaultLimit,
                            globalDefaultWindow = prefs.globalDefaultWindow,
                            hyperOsProfile = prefs.hyperOsProfile,
                            activePreset = prefs.activePreset,
                            apps = snap.apps,
                            heldNotifications = snap.held,
                            checklist = KeepAliveChecklist(
                                notificationAccess = cachedListenerPerm,
                                postNotifications = cachedPostNotifPerm,
                                autostartEnabled = prefs.autostartDone,
                                batteryNoRestrictions = cachedBatteryOk || prefs.batteryDone,
                                lockedInRecents = prefs.lockedRecentsDone,
                                pauseUnusedOff = prefs.pauseUnusedDone,
                                floatingOffForLimited = prefs.floatingOffDone,
                            ),
                            exactHeldToday = snap.exactHeldToday,
                            exactAllowedToday = snap.exactAllowedToday,
                            exactHeldWeek = snap.exactHeldWeek,
                            heldInboxCount = snap.heldInboxCount,
                            repeatBreakthroughEnabled = prefs.repeatBreakthroughEnabled,
                            autoPurgeDays = prefs.autoPurgeDays,
                            smartDigestEnabled = prefs.smartDigestEnabled,
                            dailyStats = snap.dailyStats,
                            appStatsToday = snap.appStatsToday,
                            appStatsWeek = snap.appStatsWeek,
                            themePalette = prefs.themePalette,
                            themeMode = prefs.themeMode,
                            appLanguage = prefs.appLanguage,
                            appFontStyle = prefs.appFontStyle,
                            inAppSoundsEnabled = prefs.inAppSoundsEnabled,
                            floatingNavBarEnabled = prefs.floatingNavBarEnabled,
                            navBarBlurEnabled = prefs.navBarBlurEnabled,
                            customWidgetSpec = CustomWidgetSpec.fromJson(prefs.customWidgetSpecJson),
                            isReady = true,
                        )
                    }
                    NotiCapSoundPlayer.enabled = prefs.inAppSoundsEnabled
                    val widgetSpec = CustomWidgetSpec.fromJson(prefs.customWidgetSpecJson)
                    WidgetStateStore.saveSpec(appContext, widgetSpec)
                    WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
                    NotiCapWidgetUpdater.refreshAll(appContext)
                    if (snap.remainingFocus > 0 && focusJob?.isActive != true) {
                        startFocusTicker(prefs.focusEndTimeMs)
                    }
                }
        }
    }

    fun refreshDevicePermissions() {
        viewModelScope.launch(Dispatchers.IO) {
            val listenerPerm = DeviceIntegration.isNotificationListenerEnabled(appContext)
            val postNotifPerm = DeviceIntegration.isPostNotificationsGranted(appContext)
            val batteryOk = DeviceIntegration.isBatteryUnrestricted(appContext)
            cachedListenerPerm = listenerPerm
            cachedPostNotifPerm = postNotifPerm
            cachedBatteryOk = batteryOk
            val listenerConnected = NotiCapListenerService.isConnected.value
            if (listenerPerm && !listenerConnected) {
                runCatching { NotiCapListenerService.requestServiceRebind(appContext) }
            }
            _uiState.update { current ->
                current.copy(
                    listenerPermissionGranted = listenerPerm,
                    postNotifPermissionGranted = postNotifPerm,
                    batteryUnrestricted = batteryOk,
                    serviceRunning = listenerPerm && listenerConnected,
                    checklist = current.checklist.copy(
                        notificationAccess = listenerPerm,
                        postNotifications = postNotifPerm,
                        batteryNoRestrictions = batteryOk || current.checklist.batteryNoRestrictions,
                    ),
                )
            }
        }
    }

    fun resyncInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { repository.syncInstalledApps() }
            withContext(Dispatchers.Main) {
                showToast("App list synced")
            }
        }
    }

    fun selectTab(tab: MainTab) {
        if (_uiState.value.currentTab != tab) {
            NotiCapSoundPlayer.play(UiSound.TAP)
        }
        _uiState.update { it.copy(currentTab = tab, selectedAppId = null) }
    }

    fun setStatsRange(range: StatsRange) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(statsRange = range) }
    }

    fun openAppDetail(appId: String) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(selectedAppId = appId) }
    }

    fun closeAppDetail() {
        _uiState.update { it.copy(selectedAppId = null) }
    }

    fun setOnboardingStep(step: Int) {
        val clamped = step.coerceIn(0, 2)
        _uiState.update { it.copy(onboardingStep = clamped) }
        viewModelScope.launch {
            repository.preferences.update { it.setOnboardingStep(clamped) }
        }
    }

    fun completeOnboarding() {
        NotiCapSoundPlayer.play(UiSound.SUCCESS)
        viewModelScope.launch(Dispatchers.IO) {
            repository.preferences.update { it.setOnboardingDone(true) }
            withContext(Dispatchers.Main) {
                _uiState.update {
                    it.copy(
                        currentTab = MainTab.HOME,
                        selectedAppId = null,
                    )
                }
                showToast("NotiCap Lite is ready")
            }
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            repository.preferences.update {
                it.setOnboardingStep(0)
                it.setOnboardingDone(false)
            }
        }
    }

    // --- Appearance, Theme Palettes, Languages, Fonts & Sound ---
    fun setThemePalette(palette: AppThemePalette) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(themePalette = palette) }
        viewModelScope.launch {
            repository.preferences.update { it.setThemePalette(palette) }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(themeMode = mode) }
        viewModelScope.launch {
            repository.preferences.update { it.setThemeMode(mode) }
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(appLanguage = language) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppLanguage(language) }
            showToast("Language: ${language.nativeLabel}")
        }
    }

    fun setAppFontStyle(style: AppFontStyle) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(appFontStyle = style) }
        viewModelScope.launch {
            repository.preferences.update { it.setAppFontStyle(style) }
            showToast("Font: ${style.label}")
        }
    }

    fun setInAppSoundsEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.enabled = enabled
        if (enabled) NotiCapSoundPlayer.play(UiSound.TOGGLE_ON)
        _uiState.update { it.copy(inAppSoundsEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setInAppSoundsEnabled(enabled) } }
    }

    fun setFloatingNavBarEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(floatingNavBarEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setFloatingNavBarEnabled(enabled) } }
    }

    fun setNavBarBlurEnabled(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        _uiState.update { it.copy(navBarBlurEnabled = enabled) }
        viewModelScope.launch { repository.preferences.update { it.setNavBarBlurEnabled(enabled) } }
    }

    fun setAppVersionScreenOpen(open: Boolean) {
        _uiState.update { it.copy(showAppVersionScreen = open) }
    }

    fun buildWidgetLiveSnapshot(): WidgetLiveSnapshot {
        val s = _uiState.value
        val topApp = s.apps.maxByOrNull { it.heldToday + it.allowedToday }
        return WidgetLiveSnapshot(
            heldToday = s.totalHeldRecordedToday,
            allowedToday = s.totalAllowedToday,
            focusActive = s.focusSecondsRemaining > 0,
            focusLabel = formatFocusCountdown(s.focusSecondsRemaining),
            topAppName = topApp?.name ?: "All quiet",
            topAppCount = topApp?.let { it.heldToday + it.allowedToday } ?: 0,
            masterEnabled = s.masterEnabled,
        )
    }

    fun updateCustomWidgetSpec(spec: CustomWidgetSpec) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        _uiState.update { it.copy(customWidgetSpec = spec) }
        WidgetStateStore.saveSpec(appContext, spec)
        WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
        NotiCapWidgetUpdater.refreshAll(appContext)
        viewModelScope.launch { repository.preferences.update { it.setCustomWidgetSpecJson(spec.toJson()) } }
    }

    fun pinWidgetToHomeScreen(shape: WidgetShape?) {
        NotiCapSoundPlayer.play(UiSound.SUCCESS)
        WidgetStateStore.saveSpec(appContext, _uiState.value.customWidgetSpec)
        WidgetStateStore.saveLiveSnapshot(appContext, buildWidgetLiveSnapshot())
        NotiCapWidgetUpdater.refreshAll(appContext)
        showToast(WidgetPinHelper.pinToHomeScreen(appContext, shape))
    }

    // --- Keep-alive checklist & service health ---
    fun toggleChecklistItem(action: String) {
        when (action) {
            "notificationAccess" -> {
                DeviceIntegration.openNotificationListenerSettings(appContext)
                showToast("Enable NotiCap Lite in Notification access")
            }
            "postNotifications" -> DeviceIntegration.openAppNotificationSettings(appContext)
            "battery" -> {
                if (!DeviceIntegration.openBatteryOptimizationSettings(appContext)) {
                    DeviceIntegration.openAppDetailsSettings(appContext)
                }
                viewModelScope.launch { repository.preferences.update { it.setBatteryDone(true) } }
            }
            "autostart" -> {
                val opened = DeviceIntegration.openHyperOsAutostart(appContext)
                viewModelScope.launch { repository.preferences.update { it.setAutostartDone(true) } }
                showToast(if (opened) "Turn ON Autostart for NotiCap Lite" else "Opened app settings")
            }
            "lockedInRecents" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().lockedRecentsDone
                    repository.preferences.update { it.setLockedRecentsDone(!cur) }
                }
            }
            "pauseUnusedOff" -> {
                DeviceIntegration.openAppDetailsSettings(appContext)
                viewModelScope.launch { repository.preferences.update { it.setPauseUnusedDone(true) } }
            }
            "floatingOffForLimited" -> {
                viewModelScope.launch {
                    val cur = repository.preferences.getOnce().floatingOffDone
                    repository.preferences.update { it.setFloatingOffDone(!cur) }
                }
            }
        }
    }

    fun onPostNotificationPermissionResult(granted: Boolean) {
        cachedPostNotifPerm = granted
        _uiState.update {
            it.copy(
                postNotifPermissionGranted = granted,
                checklist = it.checklist.copy(postNotifications = granted),
            )
        }
    }

    fun setHyperOsProfile(profile: HyperOsProfile) {
        viewModelScope.launch { repository.preferences.update { it.setHyperOsProfile(profile) } }
    }

    fun openOemBatterySaver() {
        if (!DeviceIntegration.openOemBatterySaver(appContext)) {
            DeviceIntegration.openBatteryOptimizationSettings(appContext)
        }
    }

    fun toggleMaster(enabled: Boolean) {
        NotiCapSoundPlayer.play(if (enabled) UiSound.TOGGLE_ON else UiSound.TOGGLE_OFF)
        viewModelScope.launch {
            repository.preferences.update { it.setMasterEnabled(enabled) }
            showToast(if (enabled) "Capping active" else "Capping paused")
        }
    }

    fun fixServiceHealth() {
        if (!DeviceIntegration.isNotificationListenerEnabled(appContext)) {
            DeviceIntegration.openNotificationListenerSettings(appContext)
            showToast("Turn ON Notification access for NotiCap Lite")
            return
        }
        val restarted = NotiCapListenerService.forceRestartListener(appContext)
        refreshDevicePermissions()
        showToast(if (restarted) "Rebinding notification listener…" else "Checking listener status")
    }

    fun openNotificationAccessSettings() {
        DeviceIntegration.openNotificationListenerSettings(appContext)
    }

    fun runLiveHealthCheck() {
        if (_uiState.value.isTestingListener) return
        viewModelScope.launch {
            _uiState.update { it.copy(isTestingListener = true) }
            val report = HealthCheckHelper.runLiveCheck(appContext)
            _uiState.update { it.copy(healthCheckReport = report, isTestingListener = false) }
            showToast(report.summary)
        }
    }

    // --- Focus Timer ---
    fun startFocus(minutes: Int) {
        NotiCapSoundPlayer.play(UiSound.TOGGLE_ON)
        val safeMinutes = minutes.coerceIn(5, 240)
        val endMs = System.currentTimeMillis() + safeMinutes * 60_000L
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(endMs, safeMinutes) }
            startFocusTicker(endMs)
            showToast("Focus on for $safeMinutes min")
        }
    }

    fun stopFocus() {
        NotiCapSoundPlayer.play(UiSound.TOGGLE_OFF)
        focusJob?.cancel()
        focusJob = null
        viewModelScope.launch {
            repository.preferences.update { it.setFocus(0L, 0) }
            _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
            showToast("Focus ended")
        }
    }

    fun extendFocus(extraMinutes: Int = 15) {
        NotiCapSoundPlayer.play(UiSound.TAP)
        viewModelScope.launch {
            val prefs = repository.preferences.getOnce()
            val base = maxOf(prefs.focusEndTimeMs, System.currentTimeMillis())
            val newEnd = base + extraMinutes * 60_000L
            val newDuration = prefs.focusDurationMinutes + extraMinutes
            repository.preferences.update { it.setFocus(newEnd, newDuration) }
            startFocusTicker(newEnd)
            showToast("Extended Focus by $extraMinutes min")
        }
    }

    private fun startFocusTicker(endMs: Long) {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (true) {
                val remaining = ((endMs - System.currentTimeMillis()) / 1000L).toInt()
                if (remaining <= 0) {
                    repository.preferences.update { it.setFocus(0L, 0) }
                    _uiState.update { it.copy(focusSecondsRemaining = 0, focusDurationMinutes = 0) }
                    showToast("Focus session finished")
                    break
                }
                _uiState.update { it.copy(focusSecondsRemaining = remaining) }
                delay(1000L)
            }
        }
    }

    // --- Apps & Rules (100% unlimited) ---
    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun setAppsFilter(filter: AppsFilter) {
        _uiState.update { it.copy(appsFilter = filter) }
    }

    fun toggleBulkSelect(appId: String) {
        _uiState.update { current ->
            val next = if (appId in current.selectedAppIdsForBulk) {
                current.selectedAppIdsForBulk - appId
            } else {
                current.selectedAppIdsForBulk + appId
            }
            current.copy(selectedAppIdsForBulk = next)
        }
    }

    fun clearBulkSelection() {
        _uiState.update { it.copy(selectedAppIdsForBulk = emptySet()) }
    }

    fun applyBulkRule(mode: AppMode, limit: Int, window: LimitWindow) {
        val ids = _uiState.value.selectedAppIdsForBulk.toList()
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            ids.forEach { pkg ->
                repository.dao.getRule(pkg)?.let { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            modeName = mode.name,
                            limitCount = limit.coerceIn(0, 100),
                            windowName = window.name,
                        ),
                    )
                }
            }
            withContext(Dispatchers.Main) {
                clearBulkSelection()
                showToast("Updated ${ids.size} apps")
            }
        }
    }

    private fun mutateRule(appId: String, transform: (AppRuleEntity) -> AppRuleEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val current = repository.dao.getRule(appId) ?: return@launch
            repository.dao.upsertRule(transform(current))
        }
    }

    fun updateAppMode(appId: String, mode: AppMode) =
        mutateRule(appId) { it.copy(modeName = mode.name) }

    fun updateAppLimit(appId: String, newLimit: Int) =
        mutateRule(appId) { it.copy(limitCount = newLimit.coerceIn(0, 100)) }

    fun updateAppWindow(appId: String, window: LimitWindow) =
        mutateRule(appId) { it.copy(windowName = window.name) }

    fun updateAppOverflow(appId: String, action: OverflowAction) =
        mutateRule(appId) { it.copy(overflowActionName = action.name) }

    fun addVipContact(appId: String, name: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + trimmed).distinct()
            rule.copy(vipContactsCsv = updated.joinToString(","))
        }
    }

    fun removeVipContact(appId: String, name: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.vipContactsCsv).filterNot { it.equals(name, true) }
        rule.copy(vipContactsCsv = updated.joinToString(","))
    }

    fun addPriorityKeyword(appId: String, keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        mutateRule(appId) { rule ->
            val updated = (NotiCapRepository.splitCsv(rule.priorityKeywordsCsv) + trimmed).distinct()
            rule.copy(priorityKeywordsCsv = updated.joinToString(","))
        }
    }

    fun removePriorityKeyword(appId: String, keyword: String) = mutateRule(appId) { rule ->
        val updated = NotiCapRepository.splitCsv(rule.priorityKeywordsCsv).filterNot { it.equals(keyword, true) }
        rule.copy(priorityKeywordsCsv = updated.joinToString(","))
    }

    fun toggleQuietSchedule(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(quietEnabled = enabled) }

    fun updateQuietScheduleHours(appId: String, startHour: Int, endHour: Int) = mutateRule(appId) {
        it.copy(quietStartHour = startHour.coerceIn(0, 23), quietEndHour = endHour.coerceIn(0, 23))
    }

    fun grantTemporaryPass(packageName: String, untilMs: Long) {
        mutateRule(packageName) { it.copy(tempPassUntilMs = untilMs) }
        showToast(if (untilMs > System.currentTimeMillis()) "Temporary pass granted" else "Pass cleared")
    }

    fun upsertChannelCap(
        packageName: String,
        channelName: String,
        limit: Int,
        window: LimitWindow,
        mode: AppMode,
    ) {
        val cleanName = channelName.trim()
        if (cleanName.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.upsertChannelCap(
                ChannelCapEntity(
                    packageName = packageName,
                    channelName = cleanName,
                    limitCount = limit.coerceIn(0, 100),
                    windowName = window.name,
                    modeName = mode.name,
                ),
            )
        }
    }

    fun deleteChannelCap(id: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.deleteChannelCap(id)
        }
    }

    fun toggleAppRepeatBreakthrough(appId: String, enabled: Boolean) =
        mutateRule(appId) { it.copy(repeatBreakthroughEnabled = enabled) }

    suspend fun computeCapPreview(
        packageName: String,
        mode: AppMode,
        limit: Int,
        window: LimitWindow,
    ): CapPreviewSummary = withContext(Dispatchers.IO) {
        repository.computeCapPreview(packageName, mode, limit, window)
    }

    suspend fun getRecentSendersForApp(packageName: String): List<String> = withContext(Dispatchers.IO) {
        val sinceMs = System.currentTimeMillis() - 14L * 24 * 60 * 60 * 1000L
        repository.dao.getEventsForAppSince(packageName, sinceMs)
            .map { it.sender.trim() }
            .filter { it.isNotBlank() }
            .distinct()
            .take(12)
    }

    // --- Held Inbox Actions ---
    fun openHeldNotification(
        id: String,
        preferExactIntent: Boolean = true,
        removeFromHeld: Boolean = true,
        launcherContext: Context? = null,
    ) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val ctx = launcherContext ?: appContext
            val cachedPi = if (preferExactIntent) {
                NotiCapListenerService.getCachedIntent(
                    eventId = ev.id,
                    sbnKey = ev.sbnKey,
                    packageName = ev.packageName,
                    sender = ev.sender,
                )
            } else {
                null
            }
            var opened = false
            if (cachedPi != null) {
                opened = DeviceIntegration.launchPendingIntent(ctx, cachedPi)
            }
            if (!opened) {
                opened = DeviceIntegration.launchApp(ctx, ev.packageName)
            }
            if (removeFromHeld && opened) {
                repository.dao.removeFromHeldInbox(ev.id)
                NotiCapListenerService.removeCachedIntent(ev.id, ev.sbnKey, ev.packageName, ev.sender)
            }
            if (!opened) {
                withContext(Dispatchers.Main) {
                    showToast("Couldn't open app directly")
                }
            }
        }
    }

    fun openHeldNotificationUrl(url: String) {
        DeviceIntegration.openUrl(appContext, url)
    }

    fun notifyCopiedNotificationText() {
        showToast("Copied text")
    }

    fun openOriginatingAppSettings(packageName: String, appName: String) {
        DeviceIntegration.openAppNotificationSettings(appContext, packageName)
        showToast("Opened $appName notification settings")
    }

    fun deleteHeldNotification(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.removeFromHeldInbox(numericId)
            withContext(Dispatchers.Main) { showToast("Removed from Held inbox") }
        }
    }

    fun alwaysAllowSender(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.getRule(ev.packageName)?.let { rule ->
                val updated = (NotiCapRepository.splitCsv(rule.vipContactsCsv) + ev.sender).distinct()
                repository.dao.upsertRule(rule.copy(vipContactsCsv = updated.joinToString(",")))
            }
            repository.dao.removeFromHeldInbox(numericId)
            withContext(Dispatchers.Main) { showToast("${ev.sender} added as VIP") }
        }
    }

    fun allowHeldOnce(id: String, launcherContext: Context? = null) {
        openHeldNotification(id, preferExactIntent = true, removeFromHeld = true, launcherContext = launcherContext)
    }

    fun resumeAppFor30Min(packageName: String) {
        grantTemporaryPass(packageName, System.currentTimeMillis() + 30L * 60_000L)
    }

    fun raiseAppCapPlusOne(packageName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val rule = repository.dao.getRule(packageName) ?: return@launch
            val next = (rule.limitCount + 1).coerceAtMost(100)
            repository.dao.upsertRule(rule.copy(limitCount = next))
            withContext(Dispatchers.Main) { showToast("${rule.appName} cap raised to $next") }
        }
    }

    fun toggleHeldPin(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldPinned(numericId, !ev.isPinned)
        }
    }

    fun snoozeHeldOneHour(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            val now = System.currentTimeMillis()
            val next = if (ev.snoozedUntilMs > now) 0L else now + 60L * 60_000L
            repository.dao.setHeldSnoozedUntil(numericId, next)
            withContext(Dispatchers.Main) {
                showToast(if (next > 0L) "Snoozed for 1 hour" else "Snooze cleared")
            }
        }
    }

    fun toggleHeldRead(id: String) {
        val numericId = id.toLongOrNull() ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val ev = repository.dao.getEventById(numericId) ?: return@launch
            repository.dao.setHeldRead(numericId, !ev.isRead)
        }
    }

    fun markAllHeldRead() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.markAllHeldRead()
            withContext(Dispatchers.Main) { showToast("All marked read") }
        }
    }

    fun clearAllHeld() {
        viewModelScope.launch(Dispatchers.IO) {
            val currentIds = repository.dao.getHeldEventsOnce().map { it.id }
            if (currentIds.isEmpty()) return@launch
            repository.dao.clearHeldInbox()
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = currentIds) }
                showToast("Cleared ${currentIds.size} held alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun clearHeldForApp(appId: String, appName: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val ids = repository.dao.getHeldEventsOnce().filter { it.packageName == appId }.map { it.id }
            if (ids.isEmpty()) return@launch
            repository.dao.clearHeldInboxForApp(appId)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = ids) }
                showToast("Cleared $appName alerts", actionLabel = "Undo", isUndoClearHeld = true)
            }
        }
    }

    fun undoClearHeld() {
        val ids = _uiState.value.recentlyClearedHeldIds
        if (ids.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            repository.dao.restoreToHeldInbox(ids)
            withContext(Dispatchers.Main) {
                _uiState.update { it.copy(recentlyClearedHeldIds = emptyList()) }
                showToast("Restored ${ids.size} alerts")
            }
        }
    }

    // --- Global defaults & presets ---
    fun updateGlobalDefault(limit: Int, window: LimitWindow) {
        viewModelScope.launch {
            repository.preferences.update { it.setGlobalDefault(limit.coerceIn(0, 100), window) }
        }
    }

    fun applyGlobalDefaultToManualApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = repository.preferences.getOnce()
            repository.dao.getAllRulesOnce()
                .filter { it.modeName == AppMode.MANUAL.name }
                .forEach { rule ->
                    repository.dao.upsertRule(
                        rule.copy(
                            limitCount = prefs.globalDefaultLimit,
                            windowName = prefs.globalDefaultWindow.name,
                        ),
                    )
                }
            withContext(Dispatchers.Main) { showToast("Applied default rule to capped apps") }
        }
    }

    fun applyCapPreset(preset: CapPreset) {
        NotiCapSoundPlayer.play(UiSound.SUCCESS)
        viewModelScope.launch(Dispatchers.IO) {
            val count = repository.applyCapPreset(preset)
            withContext(Dispatchers.Main) { showToast("${preset.label} preset applied to $count apps") }
        }
    }

    fun setGlobalRepeatBreakthrough(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setRepeatBreakthroughEnabled(enabled) } }
    }

    fun setAutoPurgeDays(days: Int) {
        viewModelScope.launch { repository.preferences.update { it.setAutoPurgeDays(days) } }
    }

    fun setSmartDigestEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.update { it.setSmartDigestEnabled(enabled) } }
    }

    // --- Local Backup, Restore & Stats Export ---
    suspend fun exportBackupJson(): String = repository.exportBackupJson()

    suspend fun importBackupJson(json: String): Int = repository.importBackupJson(json)

    fun exportStatsCsv(): String {
        val state = _uiState.value
        val sb = StringBuilder()
        sb.appendLine("day,allowed,held,total,quiet_percent")
        state.dailyStats.forEach { d ->
            sb.appendLine("${d.dayLabel},${d.allowed},${d.held},${d.total},${d.quietPercent}")
        }
        sb.appendLine()
        sb.appendLine("app_name,package_name,allowed_7d,held_7d,total_7d,quiet_percent")
        state.appStatsWeek.forEach { a ->
            sb.appendLine("\"${a.appName.replace("\"", "\"\"")}\",${a.packageName},${a.allowed},${a.held},${a.total},${a.quietPercent}")
        }
        return sb.toString()
    }

    fun exportStatsJson(): String {
        val state = _uiState.value
        val root = JSONObject()
        root.put("app", "NotiCap Lite")
        root.put("exportedAtMs", System.currentTimeMillis())
        root.put(
            "daily7d",
            JSONArray().apply {
                state.dailyStats.forEach { d ->
                    put(JSONObject().apply {
                        put("day", d.dayLabel)
                        put("allowed", d.allowed)
                        put("held", d.held)
                        put("total", d.total)
                        put("quietPercent", d.quietPercent)
                    })
                }
            },
        )
        root.put(
            "apps7d",
            JSONArray().apply {
                state.appStatsWeek.forEach { a ->
                    put(JSONObject().apply {
                        put("appName", a.appName)
                        put("packageName", a.packageName)
                        put("allowed", a.allowed)
                        put("held", a.held)
                        put("total", a.total)
                        put("quietPercent", a.quietPercent)
                    })
                }
            },
        )
        return root.toString(2)
    }

    // --- Local Rule Tester ---
    fun setDemoSheetOpen(open: Boolean) {
        _uiState.update { it.copy(isDemoSheetOpen = open) }
    }

    fun dismissBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = null) }
    }

    fun interactWithBanner(opened: Boolean) {
        val b = _uiState.value.activeBanner ?: return
        dismissBanner()
        simulateUserSignal(b.appId, opened = opened)
    }

    fun sendTestNotifications(appId: String, count: Int, type: DemoNotifType = DemoNotifType.NORMAL) {
        val app = _uiState.value.apps.find { it.id == appId } ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            var held = 0
            var allowed = 0
            repeat(count.coerceIn(1, 10)) { idx ->
                val seq = testSeq++
                val sender = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Security Code"
                    DemoNotifType.CALL_OR_ALARM -> "Incoming Call"
                    DemoNotifType.NORMAL -> "${app.name} Test"
                }
                val preview = when (type) {
                    DemoNotifType.OTP_OR_BANK -> "Your verification code is ${482100 + seq}"
                    DemoNotifType.CALL_OR_ALARM -> "Missed call from Mom"
                    DemoNotifType.NORMAL -> "Sample alert #$seq for rule testing"
                }
                val category = when (type) {
                    DemoNotifType.CALL_OR_ALARM -> android.app.Notification.CATEGORY_CALL
                    else -> android.app.Notification.CATEGORY_MESSAGE
                }
                val decision = repository.evaluateIncomingNotification(
                    sbnKey = "local_test_${now}_$seq",
                    packageName = app.id,
                    sender = sender,
                    preview = preview,
                    category = category,
                    timestampMs = now + idx * 10L,
                )
                if (decision.verdict == FilterVerdict.ALLOW || decision.verdict == FilterVerdict.EXCEPTION) {
                    allowed++
                    if (idx == 0) {
                        withContext(Dispatchers.Main) {
                            showBanner(
                                ActiveBanner(
                                    id = "banner_$seq",
                                    appId = app.id,
                                    appName = app.name,
                                    appColor = app.color,
                                    appIconKey = app.iconKey,
                                    sender = sender,
                                    preview = preview,
                                    exceptionReason = decision.exceptionReason,
                                ),
                            )
                        }
                    }
                } else {
                    held++
                }
            }
            withContext(Dispatchers.Main) {
                showToast("Rule test: $allowed allowed, $held held")
            }
        }
    }

    private fun showBanner(banner: ActiveBanner) {
        bannerJob?.cancel()
        _uiState.update { it.copy(activeBanner = banner) }
        bannerJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { it.copy(activeBanner = null) }
        }
    }

    fun simulateUserSignal(appId: String, opened: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.recordUserSignal(
                packageName = appId,
                openedDelta = if (opened) 1 else 0,
                dismissedDelta = if (!opened) 1 else 0,
            )
        }
    }

    fun dismissToast() {
        toastJob?.cancel()
        _uiState.update { it.copy(toast = null) }
    }

    fun showToast(text: String, actionLabel: String? = null, isUndoClearHeld: Boolean = false) {
        toastJob?.cancel()
        val msg = ToastMessage(
            id = System.currentTimeMillis(),
            text = text,
            actionLabel = actionLabel,
            isUndoClearHeld = isUndoClearHeld,
        )
        _uiState.update { it.copy(toast = msg) }
        toastJob = viewModelScope.launch {
            delay(if (isUndoClearHeld) 5500L else 2800L)
            _uiState.update { it.copy(toast = null) }
        }
    }

    fun formatFocusCountdown(seconds: Int): String {
        val m = seconds / 60
        val s = seconds % 60
        return "%02d:%02d".format(m, s)
    }

    private fun mapEntityToApp(
        entity: AppRuleEntity,
        recentEvents: List<NotificationEventEntity>,
        todayStart: Long,
        nowMs: Long,
    ): ManagedApp {
        val window = LimitWindow.entries.firstOrNull { it.name == entity.windowName } ?: LimitWindow.DAY
        val windowStart = repository.windowStartMillis(window, nowMs)
        val appEvents = recentEvents.filter { it.packageName == entity.packageName }
        val usedInWindow = appEvents.count { it.timestampMs >= windowStart && it.status == "ALLOWED" }
        val allowedToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "ALLOWED" || it.status == "EXCEPTION")
        }
        val heldToday = appEvents.count {
            it.timestampMs >= todayStart && (it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED")
        }
        val daysElapsed = ((nowMs - entity.firstSeenMs) / (24L * 60L * 60L * 1000L)).toInt().coerceAtLeast(0)

        return ManagedApp(
            id = entity.packageName,
            name = entity.appName,
            category = AppCategory.entries.firstOrNull { it.name == entity.categoryName } ?: AppCategory.SOCIAL,
            iconKey = entity.iconKey,
            color = Color(entity.colorArgb),
            mode = AppMode.entries.firstOrNull { it.name == entity.modeName } ?: AppMode.MANUAL,
            limit = entity.limitCount,
            window = window,
            overflowAction = OverflowAction.entries.firstOrNull { it.name == entity.overflowActionName } ?: OverflowAction.HOLD,
            usedInWindow = usedInWindow,
            allowedToday = allowedToday,
            heldToday = heldToday,
            vipContacts = NotiCapRepository.splitCsv(entity.vipContactsCsv),
            priorityKeywords = NotiCapRepository.splitCsv(entity.priorityKeywordsCsv),
            quietSchedule = QuietSchedule(entity.quietEnabled, entity.quietStartHour, entity.quietEndHour),
            alwaysAllowAll = entity.alwaysAllowAll,
            tempPassUntilMs = entity.tempPassUntilMs,
            repeatBreakthroughEnabled = entity.repeatBreakthroughEnabled,
            signals = AutoSignals(
                opened = entity.openedCount,
                dismissed = entity.dismissedCount,
                ignored = entity.ignoredCount,
                peakHourLabel = entity.peakHourBucket,
                learningDaysElapsed = daysElapsed,
                suggestedLimit = entity.suggestedLimit,
                confidence = ConfidenceLevel.entries.firstOrNull { it.name == entity.confidenceName } ?: ConfidenceLevel.LOW,
                reason = entity.suggestionReason,
                suggestionState = SuggestionState.entries.firstOrNull { it.name == entity.suggestionStateName } ?: SuggestionState.PENDING,
            ),
        )
    }

    private fun computeSevenDayStats(events: List<NotificationEventEntity>, nowMs: Long): List<DailyStat> {
        val cal = Calendar.getInstance()
        return (6 downTo 0).map { daysAgo ->
            cal.timeInMillis = nowMs - daysAgo * 24L * 3_600_000L
            cal.set(Calendar.HOUR_OF_DAY, 0)
            cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0)
            cal.set(Calendar.MILLISECOND, 0)
            val start = cal.timeInMillis
            val end = start + 24L * 3_600_000L
            val dayEvents = events.filter { it.timestampMs in start until end }
            val allowed = dayEvents.count { it.status == "ALLOWED" || it.status == "EXCEPTION" }
            val held = dayEvents.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
            val label = if (daysAgo == 0) {
                "Today"
            } else {
                synchronized(dayFormatter) { dayFormatter.format(Date(start)) }
            }
            DailyStat(dayLabel = label, allowed = allowed, held = held)
        }
    }

    private fun computeAppStats(
        events: List<NotificationEventEntity>,
        apps: List<ManagedApp>,
    ): List<AppAlertStat> {
        val appMap = apps.associateBy { it.id }
        return events
            .groupBy { it.packageName }
            .map { (pkg, list) ->
                val heldCount = list.count { it.status == "HELD" || it.status == "BUNDLE" || it.status == "DISMISSED" }
                val allowedCount = list.count { it.status == "ALLOWED" || it.status == "EXCEPTION" }
                AppAlertStat(
                    packageName = pkg,
                    appName = appMap[pkg]?.name ?: list.firstOrNull()?.appName ?: pkg,
                    allowed = allowedCount,
                    held = heldCount,
                )
            }
            .sortedByDescending { it.total }
    }

    private data class ComputedSnapshot(
        val prefs: StoredPreferences,
        val listenerConnected: Boolean,
        val apps: List<ManagedApp>,
        val held: List<HeldNotification>,
        val exactHeldToday: Int,
        val exactAllowedToday: Int,
        val exactHeldWeek: Int,
        val heldInboxCount: Int,
        val remainingFocus: Int,
        val dailyStats: List<DailyStat>,
        val appStatsToday: List<AppAlertStat>,
        val appStatsWeek: List<AppAlertStat>,
    )

    private data class Quint<A, B, C, D, E>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
        val fifth: E,
    )
}
