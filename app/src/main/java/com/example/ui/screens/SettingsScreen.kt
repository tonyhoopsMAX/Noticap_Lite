package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.data.widget.WidgetShape
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSettingRow
import com.example.ui.components.ExpressiveSettingSwitchRow
import com.example.ui.components.SegmentedPosition
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.DeviceIntegration
import com.example.util.LocalAppStrings

@Composable
fun SettingsScreen(
    state: NotiCapUiState,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit,
    onSetRepeatBreakthrough: (Boolean) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
    onOpenRuleTester: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenTerms: () -> Unit,
    onSetSmartDigest: (Boolean) -> Unit = {},
    onExportBackup: () -> Unit = {},
    onImportBackup: () -> Unit = {},
    onOpenAppVersion: () -> Unit = {},
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectFontStyle: (AppFontStyle) -> Unit = {},
    onSelectThemePalette: (AppThemePalette) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSetInAppSounds: (Boolean) -> Unit = {},
    onSetFloatingNavBar: (Boolean) -> Unit = {},
    onSetNavBarBlur: (Boolean) -> Unit = {},
    onPinWidget: (WidgetShape) -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    var activeSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }

    val checklistDone = state.checklist.completedCount(state.hyperOsProfile)
    val checklistTotal = state.checklist.totalCount(state.hyperOsProfile)
    val isListenerStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val hasBatteryWarning = !state.checklist.batteryNoRestrictions ||
        (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("settings_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "settings_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.settingsTitle,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Themes, sound, rules & offline privacy",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // Urgent listener alert when stopped
        if (isListenerStopped) {
            item(key = "settings_stopped_alert") {
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = if (!state.listenerPermissionGranted) {
                        "Notification Access is off"
                    } else {
                        "Filtering service stopped"
                    },
                    subtitle = "Tap to restore filtering so app caps can run.",
                    position = SegmentedPosition.SINGLE,
                    iconBg = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.onError,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    titleColor = MaterialTheme.colorScheme.onErrorContainer,
                    subtitleColor = MaterialTheme.colorScheme.onErrorContainer,
                    badgeText = "Fix",
                    badgeBg = MaterialTheme.colorScheme.error,
                    badgeFg = MaterialTheme.colorScheme.onError,
                    onClick = { onToggleChecklist("notificationAccess") },
                    modifier = Modifier.testTag("settings_urgent_listener_row"),
                )
            }
        }

        // Group 1: Three Themes + System/Light/Dark + Sound + Navigation
        item(key = "group_appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Themes & sound")
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 6.dp,
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Color theme",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${state.themePalette.label} · ${state.themePalette.subtitle}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        // 3 distinct theme palette cards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AppThemePalette.entries.forEach { palette ->
                                val selected = state.themePalette == palette
                                val bg = if (isDark) palette.darkPreviewBg else palette.lightPreviewBg
                                val primary = if (isDark) palette.darkPreviewPrimary else palette.lightPreviewPrimary
                                val accent = if (isDark) palette.darkPreviewAccent else palette.lightPreviewAccent
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainer
                                    },
                                    border = BorderStroke(
                                        width = if (selected) 1.5.dp else 1.dp,
                                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 76.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onSelectThemePalette(palette) }
                                        .testTag("theme_palette_${palette.name.lowercase()}"),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(horizontalArrangement = Arrangement.spacedBy((-4).dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(bg),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(primary),
                                                )
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(accent),
                                                )
                                            }
                                            if (selected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected theme",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                        Text(
                                            text = palette.label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        // System / Light / Dark mode selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Appearance · ${state.themeMode.subtitle}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ThemeMode.entries.forEach { mode ->
                                    FilterChip(
                                        selected = state.themeMode == mode,
                                        onClick = { onSelectThemeMode(mode) },
                                        label = { Text(mode.label, maxLines = 1) },
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("theme_chip_${mode.name.lowercase()}"),
                                    )
                                }
                            }
                        }
                    }
                }
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "In-app sounds",
                    subtitle = "Soft chimes for taps, toggles & focus controls",
                    checked = state.inAppSoundsEnabled,
                    onCheckedChange = onSetInAppSounds,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.ViewCarousel,
                    title = "Floating navigation bar",
                    subtitle = "Rounded floating bottom bar over screens",
                    checked = state.floatingNavBarEnabled,
                    onCheckedChange = onSetFloatingNavBar,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.BlurOn,
                    title = "Translucent nav bar",
                    subtitle = "Soft frosted backdrop behind the bottom bar",
                    checked = state.navBarBlurEnabled,
                    onCheckedChange = onSetNavBarBlur,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                )
                // Offline home screen widget quick pin
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 6.dp,
                        topEnd = 6.dp,
                        bottomStart = 20.dp,
                        bottomEnd = 20.dp,
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Home screen widgets",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Pin a lightweight offline counter to your home screen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(
                                WidgetShape.CIRCLE to "Circle",
                                WidgetShape.CLOUD to "Cloud",
                                WidgetShape.PILL_CARD to "Pill",
                            ).forEach { (shape, label) ->
                                OutlinedButton(
                                    onClick = { onPinWidget(shape) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("pin_widget_${shape.name.lowercase()}"),
                                ) {
                                    Text(label, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Group 2: Protection & OEM
        item(key = "group_protection") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Rules & keep-alive")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Tune,
                    title = "Presets & default cap",
                    subtitle = buildString {
                        state.activePreset?.let { append("${it.label} preset · ") }
                        append("${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel}")
                    },
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = { activeSheet = SettingsSheetType.RULES_PRESETS },
                    modifier = Modifier.testTag("settings_row_rules_presets"),
                )
                val (badgeLabel, badgeBg, badgeFg) = when {
                    isListenerStopped -> Triple(
                        "Stopped",
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer,
                    )
                    hasBatteryWarning -> Triple(
                        "Check",
                        semantic.warningContainer,
                        semantic.onWarningContainer,
                    )
                    else -> Triple(
                        "Ready",
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = "Permissions & OEM battery guide",
                    subtitle = "${state.hyperOsProfile.label} · $checklistDone/$checklistTotal checks ready" +
                        if (DeviceIntegration.isStrictChineseOem()) " · Strict battery rules" else "",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = when {
                        isListenerStopped -> MaterialTheme.colorScheme.errorContainer
                        hasBatteryWarning -> semantic.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = when {
                        isListenerStopped -> MaterialTheme.colorScheme.error
                        hasBatteryWarning -> semantic.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    badgeText = badgeLabel,
                    badgeBg = badgeBg,
                    badgeFg = badgeFg,
                    onClick = { activeSheet = SettingsSheetType.KEEP_ALIVE_OEM },
                    modifier = Modifier.testTag("settings_row_keep_alive"),
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Security,
                    title = "Repeat breakthrough",
                    subtitle = "Let urgent repeat alerts (3+ in 10 min) break through caps",
                    checked = state.repeatBreakthroughEnabled,
                    onCheckedChange = onSetRepeatBreakthrough,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Science,
                    title = "Test filtering rules locally",
                    subtitle = "Simulate incoming alerts, VIPs, and OTPs safely",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenRuleTester,
                    modifier = Modifier.testTag("open_rule_tester_button"),
                )
            }
        }

        // Group 3: Preferences & Local Backup
        item(key = "group_qol") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Preferences & backup")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Translate,
                    title = "${strings.languageLabel} & ${strings.fontStyleLabel.lowercase()}",
                    subtitle = "${state.appLanguage.nativeLabel} · ${state.appFontStyle.label}",
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { activeSheet = SettingsSheetType.LANGUAGE_FONT },
                    modifier = Modifier.testTag("settings_row_language_font"),
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Layers,
                    title = "Smart digest bundles",
                    subtitle = "Group overflow alerts into quiet low-priority summaries",
                    checked = state.smartDigestEnabled,
                    onCheckedChange = onSetSmartDigest,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.CloudUpload,
                    title = "Export local backup (JSON)",
                    subtitle = "Save all rules, channels & settings to your phone",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onExportBackup,
                    modifier = Modifier.testTag("settings_export_backup"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.CloudDownload,
                    title = "Restore local backup (JSON)",
                    subtitle = "Import saved rules without storage permissions",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onImportBackup,
                    modifier = Modifier.testTag("settings_import_backup"),
                )
            }
        }

        // Group 4: Help & About
        item(key = "group_help") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Help & about")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "NotiCap Lite guide (3 pages)",
                    subtitle = "Simple walkthrough of capping, stats & safety",
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("settings_open_guide_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Gavel,
                    title = "Privacy & terms",
                    subtitle = "100% offline · no accounts, no tracking, no ads",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenTerms,
                    modifier = Modifier.testTag("settings_open_terms_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "First-time setup walkthrough",
                    subtitle = "Replay the quick 3-step setup guide",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onReplayOnboarding,
                    modifier = Modifier.testTag("replay_onboarding_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Info,
                    title = "About NotiCap Lite",
                    subtitle = "v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Open-source licenses",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    badgeText = "v${BuildConfig.VERSION_NAME}",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    badgeFg = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAppVersion,
                    modifier = Modifier.testTag("settings_row_app_version"),
                )
            }
        }

        // Honest offline footer
        item(key = "settings_privacy_footer") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Offline by design",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "NotiCap Lite has zero internet permission, zero telemetry, zero AI cloud calls, and zero in-app purchases. Everything stays on your phone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    val openSheet = activeSheet
    if (openSheet != null) {
        SettingsDetailSheet(
            sheetType = openSheet,
            state = state,
            onDismiss = { activeSheet = null },
            onUpdateGlobalDefault = onUpdateGlobalDefault,
            onApplyGlobalToManual = onApplyGlobalToManual,
            onApplyPreset = onApplyPreset,
            onSetAutoPurgeDays = onSetAutoPurgeDays,
            onSetHyperOsProfile = onSetHyperOsProfile,
            onToggleChecklist = onToggleChecklist,
            onRequestPostNotifPermission = onRequestPostNotifPermission,
            onOpenOemBatterySaver = onOpenOemBatterySaver,
            onSelectLanguage = onSelectLanguage,
            onSelectFontStyle = onSelectFontStyle,
        )
    }
}
