package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.data.widget.CustomWidgetSpec
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.HealthCheckReport

enum class MainTab(val label: String) {
    HOME("Home"),
    APPS("Apps"),
    HELD("Held"),
    STATS("Stats"),
    SETTINGS("Settings"),
}

enum class LimitWindow(val label: String, val shortLabel: String) {
    MINUTE("Minute", "min"),
    HOUR("Hour", "hr"),
    DAY("Day", "day"),
    WEEK("Week", "wk"),
}

enum class AppMode(val label: String) {
    MANUAL("Manual"),
    AUTO("Auto"),
    FIRST_THEN_HOLD("1st Only"),
    UNLIMITED("Unlimited"),
}

enum class OverflowAction(val label: String, val description: String) {
    HOLD("Hold silently", "Save in Held inbox with no sound or popup"),
    BUNDLE("Bundle into summary", "Group extra alerts into one quiet summary"),
    DISMISS("Dismiss", "Drop extra alerts permanently"),
}

enum class ConfidenceLevel(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
}

enum class AppsFilter(val label: String) {
    ALL("All"),
    LIMITED("Capped"),
    AUTO("Auto"),
    UNLIMITED("Unlimited"),
}

enum class HeldFilter(val label: String) {
    ALL("All"),
    PINNED("Pinned"),
    UNREAD("Unread"),
    SNOOZED("Snoozed"),
}

enum class AppCategory(val label: String) {
    MESSAGING("Messaging"),
    SOCIAL("Social"),
    VIDEO("Video"),
    EMAIL("Email"),
    SHOPPING("Shopping"),
    GAME("Game"),
    BANKING("Banking"),
}

enum class DemoNotifType(val label: String) {
    NORMAL("Normal"),
    OTP_OR_BANK("OTP / Bank"),
    CALL_OR_ALARM("Call / Alarm"),
}

enum class CapPreset(
    val label: String,
    val tagline: String,
    val summary: String,
) {
    WORK(
        label = "Work",
        tagline = "Messaging & Email open · Social capped",
        summary = "Messaging & Email 8/day · Social & Video 2/day · Shopping & Games 1/day · Banking Unlimited",
    ),
    STUDENT(
        label = "Student",
        tagline = "Focus-first for study & classes",
        summary = "Messaging 5/day · Email 6/day · Social & Video 1/day · Games 1/wk · Banking Unlimited",
    ),
    MINIMAL(
        label = "Minimal",
        tagline = "Ultra-calm · 1/day for noisy apps",
        summary = "Messaging & Email 3/day · Social, Video & Shopping 1/day · Games 1/wk · Banking Unlimited",
    ),
    WEEKEND(
        label = "Weekend",
        tagline = "Chats relaxed · Work email quiet",
        summary = "Messaging 12/day · Email 2/day · Social 4/day · Video 5/day · Shopping 2/day · Banking Unlimited",
    ),
    TRAVEL(
        label = "Travel",
        tagline = "Urgent alerts & banking prioritized",
        summary = "Messaging 15/day · Email 10/day · Social & Games 1/day · Shopping 3/day · Banking Unlimited",
    ),
}

enum class StatsRange(val label: String) {
    TODAY("Today"),
    WEEK("7 Days"),
}

data class AppAlertStat(
    val packageName: String,
    val appName: String,
    val allowed: Int,
    val held: Int,
) {
    val total: Int get() = allowed + held
    val quietPercent: Int
        get() = if (total == 0) 0 else ((held.toFloat() / total.toFloat()) * 100f).toInt()
}

data class AutoSignals(
    val opened: Int,
    val dismissed: Int,
    val ignored: Int,
    val peakHourLabel: String,
    val learningDaysElapsed: Int,
    val suggestedLimit: Int,
    val confidence: ConfidenceLevel,
    val reason: String,
    val suggestionState: SuggestionState = SuggestionState.PENDING,
) {
    val total: Int get() = (opened + dismissed + ignored).coerceAtLeast(1)
    val openRate: Float get() = opened.toFloat() / total.toFloat()
}

enum class SuggestionState {
    PENDING,
    ACCEPTED,
    REJECTED,
}

data class QuietSchedule(
    val enabled: Boolean = false,
    val startHour: Int = 22,
    val endHour: Int = 7,
) {
    fun format(): String {
        val s = "%02d:00".format(startHour)
        val e = "%02d:00".format(endHour)
        return "$s – $e"
    }
}

data class ChannelCap(
    val id: Long,
    val packageName: String,
    val channelName: String,
    val limitCount: Int,
    val window: LimitWindow,
    val mode: AppMode,
) {
    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.MANUAL, AppMode.AUTO -> "$limitCount / ${window.shortLabel}"
        }
}

data class CapPreviewSummary(
    val hasHistory: Boolean,
    val yesterdayTotal: Int,
    val yesterdayWouldHold: Int,
    val sevenDayTotal: Int,
    val sevenDayWouldHold: Int,
    val headline: String,
)

data class ManagedApp(
    val id: String,
    val name: String,
    val category: AppCategory,
    val iconKey: String,
    val color: Color,
    val mode: AppMode,
    val limit: Int,
    val window: LimitWindow,
    val overflowAction: OverflowAction = OverflowAction.HOLD,
    val usedInWindow: Int = 0,
    val allowedToday: Int = 0,
    val heldToday: Int = 0,
    val vipContacts: List<String> = emptyList(),
    val priorityKeywords: List<String> = emptyList(),
    val quietSchedule: QuietSchedule = QuietSchedule(),
    val alwaysAllowAll: Boolean = false,
    val tempPassUntilMs: Long = 0L,
    val repeatBreakthroughEnabled: Boolean = true,
    val signals: AutoSignals,
) {
    val isTempPassActive: Boolean
        get() = tempPassUntilMs > System.currentTimeMillis()

    val effectiveLimit: Int
        get() = when (mode) {
            AppMode.UNLIMITED -> Int.MAX_VALUE
            AppMode.FIRST_THEN_HOLD -> 1
            AppMode.AUTO, AppMode.MANUAL -> limit
        }

    val ruleLabel: String
        get() = when (mode) {
            AppMode.UNLIMITED -> "Unlimited"
            AppMode.FIRST_THEN_HOLD -> "1st Only / ${window.shortLabel}"
            AppMode.AUTO -> "Auto · $limit / ${window.shortLabel}"
            AppMode.MANUAL -> "$limit / ${window.shortLabel}"
        }

    val usageProgress: Float
        get() = when {
            mode == AppMode.UNLIMITED -> 0.15f
            mode == AppMode.FIRST_THEN_HOLD -> if (usedInWindow > 0) 1f else 0f
            limit <= 0 -> 1f
            else -> (usedInWindow.toFloat() / limit.toFloat()).coerceIn(0f, 1f)
        }
}

data class HeldNotification(
    val id: String,
    val appId: String,
    val sender: String,
    val preview: String,
    val minutesAgo: Int,
    val bundledCount: Int = 1,
    val timestampLabel: String,
    val timestampMs: Long = 0L,
    val sbnKey: String = "",
    val holdReason: String? = null,
    val isPinned: Boolean = false,
    val isRead: Boolean = false,
    val snoozedUntilMs: Long = 0L,
    val duplicateCount: Int = 1,
    val duplicateTimestamps: List<Long> = emptyList(),
    val channelTag: String = "",
) {
    val isSnoozed: Boolean
        get() = snoozedUntilMs > System.currentTimeMillis()
}

data class ActiveBanner(
    val id: String,
    val appId: String,
    val appName: String,
    val appColor: Color,
    val appIconKey: String,
    val sender: String,
    val preview: String,
    val exceptionReason: String? = null,
)

data class DailyStat(
    val dayLabel: String,
    val allowed: Int,
    val held: Int,
) {
    val total: Int get() = allowed + held
    val quietPercent: Int
        get() = if (total == 0) 0 else ((held.toFloat() / total.toFloat()) * 100f).toInt()
}

enum class HyperOsProfile(
    val label: String,
    val subtitle: String,
    val supportsRecentsLock: Boolean = false,
    val supportsAutostartSetting: Boolean = true,
    val supportsFloatingWindowStep: Boolean = true,
    val autostartTitle: String = "Enable background autostart",
    val autostartSubtitle: String = "Allows NotiCap Lite to resume automatically after reboot",
    val batterySubtitle: String = "Prevents Android from putting NotiCap Lite to sleep",
    val note: String? = null,
) {
    UNIVERSAL(
        label = "Standard Android",
        subtitle = "Pixel, Motorola, Nothing, Sony & stock Android devices",
        supportsRecentsLock = false,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = false,
        batterySubtitle = "Set Battery usage to Unrestricted so NotiCap Lite stays active",
        note = "Stock Android doesn't need vendor autostart or Recents lock. Just allow unrestricted battery & turn off Pause unused activity.",
    ),
    SAMSUNG(
        label = "Samsung One UI",
        subtitle = "Galaxy devices with Sleeping apps & Battery limits",
        supportsRecentsLock = true,
        supportsAutostartSetting = false,
        supportsFloatingWindowStep = true,
        batterySubtitle = "Set to Unrestricted and exclude NotiCap Lite from Sleeping apps",
        note = "On Galaxy phones, add NotiCap Lite to Never sleeping apps under Battery settings.",
    ),
    ONEPLUS_OPPO(
        label = "OnePlus / Oppo / Realme",
        subtitle = "OxygenOS, ColorOS & Realme UI background launch rules",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Allow Auto-launch",
        autostartSubtitle = "Allows NotiCap Lite to stay active after closing apps",
        batterySubtitle = "Allow background activity and disable battery optimization",
    ),
    VIVO_HONOR(
        label = "Vivo / iQOO / Honor",
        subtitle = "Funtouch OS, OriginOS & MagicOS power guards",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Auto-start",
        autostartSubtitle = "Required so the system doesn't kill the listener",
        batterySubtitle = "Allow high background power usage / manual launch",
    ),
    STANDARD(
        label = "Xiaomi / HyperOS",
        subtitle = "Full MIUI / HyperOS with Recents lock & floating windows",
        supportsRecentsLock = true,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = true,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap Lite to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
    ),
    BUDGET_GLOBAL(
        label = "Budget / Global HyperOS",
        subtitle = "Stripped builds without Split screen, Recents lock, or floating windows",
        supportsRecentsLock = false,
        supportsAutostartSetting = true,
        supportsFloatingWindowStep = false,
        autostartTitle = "Enable Autostart",
        autostartSubtitle = "Allows NotiCap Lite to resume after a phone reboot",
        batterySubtitle = "Set Battery Saver to No restrictions",
        note = "Split screen, Recents lock, and Floating windows are skipped automatically on stripped HyperOS builds.",
    ),
}

data class KeepAliveChecklist(
    val notificationAccess: Boolean = false,
    val postNotifications: Boolean = false,
    val autostartEnabled: Boolean = false,
    val batteryNoRestrictions: Boolean = false,
    val lockedInRecents: Boolean = false,
    val pauseUnusedOff: Boolean = false,
    val floatingOffForLimited: Boolean = false,
) {
    fun completedCount(profile: HyperOsProfile): Int {
        var count = 0
        if (notificationAccess) count++
        if (postNotifications) count++
        if (batteryNoRestrictions) count++
        if (profile.supportsAutostartSetting && autostartEnabled) count++
        if (profile.supportsRecentsLock && lockedInRecents) count++ else if (!profile.supportsRecentsLock && pauseUnusedOff) count++
        if (profile.supportsFloatingWindowStep && floatingOffForLimited) count++
        return count
    }

    fun totalCount(profile: HyperOsProfile): Int {
        var total = 4
        if (profile.supportsAutostartSetting) total++
        if (profile.supportsFloatingWindowStep) total++
        return total
    }
}

data class ToastMessage(
    val id: Long,
    val text: String,
    val actionLabel: String? = null,
    val isUndoClearHeld: Boolean = false,
)

data class NotiCapUiState(
    val showOnboarding: Boolean = true,
    val onboardingStep: Int = 0,
    val currentTab: MainTab = MainTab.HOME,
    val selectedAppId: String? = null,
    val masterEnabled: Boolean = true,
    val serviceRunning: Boolean = false,
    val listenerPermissionGranted: Boolean = false,
    val postNotifPermissionGranted: Boolean = false,
    val batteryUnrestricted: Boolean = false,
    val focusSecondsRemaining: Int = 0,
    val focusDurationMinutes: Int = 0,
    val globalDefaultLimit: Int = 3,
    val globalDefaultWindow: LimitWindow = LimitWindow.DAY,
    val hyperOsProfile: HyperOsProfile = HyperOsProfile.UNIVERSAL,
    val activePreset: CapPreset? = null,
    val apps: List<ManagedApp> = emptyList(),
    val channelCaps: List<ChannelCap> = emptyList(),
    val heldNotifications: List<HeldNotification> = emptyList(),
    val checklist: KeepAliveChecklist = KeepAliveChecklist(),
    val activeBanner: ActiveBanner? = null,
    val searchQuery: String = "",
    val appsFilter: AppsFilter = AppsFilter.ALL,
    val selectedAppIdsForBulk: Set<String> = emptySet(),
    val isDemoSheetOpen: Boolean = false,
    val toast: ToastMessage? = null,
    val recentlyClearedHeldIds: List<Long> = emptyList(),
    val exactHeldToday: Int = 0,
    val exactAllowedToday: Int = 0,
    val exactHeldWeek: Int = 0,
    val heldInboxCount: Int = 0,
    val healthCheckReport: HealthCheckReport = HealthCheckReport(),
    val isTestingListener: Boolean = false,
    val repeatBreakthroughEnabled: Boolean = true,
    val autoPurgeDays: Int = 30,
    val smartDigestEnabled: Boolean = true,
    val dailyStats: List<DailyStat> = emptyList(),
    val appStatsToday: List<AppAlertStat> = emptyList(),
    val appStatsWeek: List<AppAlertStat> = emptyList(),
    val statsRange: StatsRange = StatsRange.WEEK,
    // Appearance, Language, Font, Sound & Navigation
    val themePalette: AppThemePalette = AppThemePalette.OBSIDIAN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appLanguage: AppLanguage = AppLanguage.ENGLISH,
    val appFontStyle: AppFontStyle = AppFontStyle.SPACE_GROTESK,
    val inAppSoundsEnabled: Boolean = true,
    val floatingNavBarEnabled: Boolean = true,
    val navBarBlurEnabled: Boolean = true,
    val showAppVersionScreen: Boolean = false,
    val customWidgetSpec: CustomWidgetSpec = CustomWidgetSpec(),
    val isReady: Boolean = false,
) {
    val totalAllowedToday: Int get() = maxOf(exactAllowedToday, apps.sumOf { it.allowedToday })
    val totalHeldToday: Int get() = maxOf(heldInboxCount, heldNotifications.size)
    val totalHeldRecordedToday: Int get() = maxOf(exactHeldToday, apps.sumOf { it.heldToday })
    val quietPercentToday: Int
        get() {
            val total = totalAllowedToday + totalHeldRecordedToday
            return if (total == 0) 0 else ((totalHeldRecordedToday.toFloat() / total.toFloat()) * 100f).toInt()
        }
    val cappedAppsCount: Int get() = apps.count { it.mode != AppMode.UNLIMITED && !it.alwaysAllowAll }
    val isFocusActive: Boolean get() = focusSecondsRemaining > 0
    val hasMissingRequiredPermission: Boolean
        get() = !listenerPermissionGranted
}
