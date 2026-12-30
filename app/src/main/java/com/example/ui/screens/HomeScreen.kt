package com.example.ui.screens

import androidx.compose.animation.animateContentSize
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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppMode
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.ui.components.AllowanceDots
import com.example.ui.components.AppIconBadge
import com.example.ui.components.ExpressiveWavyProgress
import com.example.ui.components.PermissionAlertBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.SegmentedPosition
import com.example.ui.components.segmentedPositionFor
import com.example.ui.components.segmentedShape
import com.example.ui.theme.LocalSemanticColors
import com.example.util.DeviceIntegration

@Composable
fun HomeScreen(
    state: NotiCapUiState,
    countdownText: String,
    onToggleMaster: (Boolean) -> Unit,
    onStartFocus: (Int) -> Unit,
    onStopFocus: () -> Unit,
    onFixService: () -> Unit,
    onOpenNotificationAccess: () -> Unit = onFixService,
    onRequestPostNotifPermission: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onOpenAppDetail: (String) -> Unit,
    onViewHeld: () -> Unit,
    onViewAllApps: () -> Unit = {},
    onOpenStats: () -> Unit = {},
    onRunHealthCheck: () -> Unit = {},
    onExtendFocus: () -> Unit = {},
) {
    val semantic = LocalSemanticColors.current
    val haptics = LocalHapticFeedback.current
    var selectedFocusMinutes by remember { mutableIntStateOf(30) }

    val noisiestApps = remember(state.apps) {
        state.apps.sortedByDescending { it.heldToday + it.allowedToday }.take(3)
    }
    val totalToday = (state.totalAllowedToday + state.totalHeldRecordedToday).coerceAtLeast(1)
    val heldShare = (state.totalHeldRecordedToday.toFloat() / totalToday.toFloat()).coerceIn(0f, 1f)
    val focusDurationTotalSec = (state.focusDurationMinutes.coerceAtLeast(1) * 60).toFloat()
    val focusProgress = if (state.focusSecondsRemaining > 0) {
        (1f - state.focusSecondsRemaining.toFloat() / focusDurationTotalSec).coerceIn(0f, 1f)
    } else {
        0f
    }

    val isStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val statusText = when {
        !state.listenerPermissionGranted -> "Filtering stopped · access off"
        !state.serviceRunning -> "Filtering stopped · listener idle"
        !state.masterEnabled -> "Filtering paused"
        state.focusSecondsRemaining > 0 -> "Filtering on · Focus active"
        else -> "Filtering on"
    }
    val statusColor = when {
        isStopped -> MaterialTheme.colorScheme.error
        !state.masterEnabled -> semantic.warning
        else -> MaterialTheme.colorScheme.primary
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // Clean Lite Header: Brand + LITE pill + Filtering status + Pause/Resume
        item(key = "home_header") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "NotiCap",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                        )
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Text(
                                text = "LITE",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onOpenStats)
                            .testTag("home_today_ratio_pill"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(semantic.held),
                            )
                            Text(
                                text = "${state.totalHeldRecordedToday}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "·",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(semantic.allowed),
                            )
                            Text(
                                text = "${state.totalAllowedToday}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = "View Stats",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(statusColor),
                        )
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isStopped) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleMaster(!state.masterEnabled)
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("master_toggle"),
                    ) {
                        Icon(
                            imageVector = if (state.masterEnabled) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (state.masterEnabled) "Pause" else "Resume",
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        // Critical Permission / Stopped Listener Alerts
        if (!state.listenerPermissionGranted) {
            item(key = "home_missing_listener") {
                PermissionAlertBanner(
                    title = "Notification Access is off",
                    reason = "NotiCap Lite can't cap or hold notifications until Notification Access is enabled.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        } else if (!state.serviceRunning) {
            item(key = "home_listener_stopped") {
                PermissionAlertBanner(
                    title = "Filtering stopped by Android",
                    reason = "Tap Restart listener, or toggle NotiCap Lite Off and On in Notification Access settings.",
                    actionLabel = "Restart listener",
                    onAction = onFixService,
                    secondaryActionLabel = "Open Notification Access settings",
                    onSecondaryAction = onOpenNotificationAccess,
                    modifier = Modifier.testTag("fix_service_button"),
                )
            }
        }

        // Single dominant Hero Card: Held vs Allowed today + weekly total + primary CTA
        item(key = "home_hero") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${state.totalHeldRecordedToday}",
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                            )
                            Text(
                                text = "held quietly today",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "${state.exactHeldWeek} held this week · ${state.totalAllowedToday} allowed today",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        ) {
                            Text(
                                text = "${state.quietPercentToday}% calm",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ExpressiveWavyProgress(
                            progress = heldShare,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeWidth = 3.2.dp,
                            amplitude = 2.dp,
                            wavelength = 20.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "100% on-device · zero bloat",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = "${state.totalHeldToday} in inbox",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onViewHeld,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 50.dp)
                                .testTag("view_held_inbox_button"),
                        ) {
                            Text(
                                text = "View Held inbox",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        OutlinedButton(
                            onClick = onOpenStats,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 50.dp)
                                .testTag("home_open_stats_button"),
                        ) {
                            Text(
                                text = "7-day graph",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                }
            }
        }

        // Focus Session Card
        item(key = "home_focus") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    1.dp,
                    if (state.isFocusActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.outlineVariant,
                ),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Focus",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (state.focusSecondsRemaining > 0) {
                                    "Calls, alarms, VIPs & detected OTPs still break through"
                                } else {
                                    "Hold non-essential alerts temporarily"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (state.focusSecondsRemaining > 0) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = countdownText,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    if (state.focusSecondsRemaining > 0) {
                        ExpressiveWavyProgress(
                            progress = focusProgress,
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeWidth = 3.2.dp,
                            amplitude = 2.2.dp,
                            wavelength = 18.dp,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExtendFocus()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_extend_button"),
                            ) {
                                Text("+15 min")
                            }
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onStopFocus()
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_stop_button"),
                            ) {
                                Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("End")
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(15, 30, 60).forEach { mins ->
                                FilterChip(
                                    selected = selectedFocusMinutes == mins,
                                    onClick = { selectedFocusMinutes = mins },
                                    label = { Text("$mins min", maxLines = 1, softWrap = false) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("focus_${mins}_button"),
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onStartFocus(selectedFocusMinutes)
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("focus_now_button"),
                            ) {
                                Text("Start", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        // Noisiest Apps Today (top 3)
        item(key = "home_noisiest_header") {
            SectionHeader(
                title = "Noisiest apps today",
                showWavyAccent = true,
                trailing = {
                    TextButton(
                        onClick = onViewAllApps,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("home_view_all_apps"),
                    ) {
                        Text("View all")
                    }
                },
            )
        }

        if (noisiestApps.isNotEmpty()) {
            item(key = "home_noisiest_group") {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    noisiestApps.forEachIndexed { idx, app ->
                        NoisyAppRow(
                            app = app,
                            position = segmentedPositionFor(idx, noisiestApps.size),
                            onClick = { onOpenAppDetail(app.id) },
                        )
                    }
                }
            }
        }

        // Listener & Battery Health Check Card
        item(key = "home_health_check") {
            val batteryMissing = !state.checklist.batteryNoRestrictions
            val listenerBad = !state.listenerPermissionGranted || !state.serviceRunning
            val report = state.healthCheckReport
            val borderColor = when {
                listenerBad -> MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                batteryMissing -> semantic.warning.copy(alpha = 0.55f)
                else -> MaterialTheme.colorScheme.outlineVariant
            }
            val iconVector = when {
                listenerBad -> Icons.Outlined.ErrorOutline
                batteryMissing -> Icons.Outlined.WarningAmber
                else -> Icons.Outlined.CheckCircle
            }
            val iconTint = when {
                listenerBad -> MaterialTheme.colorScheme.error
                batteryMissing -> semantic.warning
                else -> MaterialTheme.colorScheme.primary
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, borderColor),
                tonalElevation = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_health_check_card"),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = null,
                            tint = iconTint,
                            modifier = Modifier.size(22.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when {
                                    listenerBad -> "Listener check needed"
                                    batteryMissing -> "Battery optimization restricted"
                                    else -> "Health check ready"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = when {
                                    batteryMissing -> DeviceIntegration.strictOemAdvice(state.hyperOsProfile)
                                    report.probeSucceeded == true && report.probeLatencyMs != null ->
                                        "Last probe passed in ${report.probeLatencyMs} ms"
                                    else -> report.summary
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onRunHealthCheck,
                            enabled = !state.isTestingListener,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_health_probe_button"),
                        ) {
                            if (state.isTestingListener) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            } else {
                                Icon(Icons.Outlined.HealthAndSafety, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (state.isTestingListener) "Testing…" else "Test listener",
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        if (batteryMissing) {
                            OutlinedButton(
                                onClick = onOpenBatterySettings,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("home_fix_battery_button"),
                            ) {
                                Text("Battery settings", maxLines = 1, softWrap = false)
                            }
                        } else if (!state.postNotifPermissionGranted) {
                            OutlinedButton(
                                onClick = onRequestPostNotifPermission,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("fix_post_notif_button"),
                            ) {
                                Text("Allow alerts", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NoisyAppRow(
    app: ManagedApp,
    position: SegmentedPosition,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val atCap = app.mode != AppMode.UNLIMITED && app.usedInWindow >= app.effectiveLimit
    val usageSummary = when (app.mode) {
        AppMode.UNLIMITED -> "Unlimited"
        AppMode.FIRST_THEN_HOLD -> if (app.usedInWindow > 0) "1 of 1 used" else "0 of 1 used"
        AppMode.MANUAL, AppMode.AUTO -> "${app.usedInWindow} of ${app.limit} used"
    }

    Surface(
        shape = segmentedShape(position),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clip(segmentedShape(position))
            .clickable(onClick = onClick)
            .semantics {
                contentDescription = "${app.name}, $usageSummary"
            }
            .testTag("noisy_app_${app.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(
                iconKey = app.iconKey,
                color = app.color,
                size = 40.dp,
                packageName = app.id,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = usageSummary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (atCap) semantic.warning else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            when {
                app.mode == AppMode.UNLIMITED -> Unit
                app.effectiveLimit in 1..5 -> {
                    AllowanceDots(
                        used = app.usedInWindow,
                        limit = app.effectiveLimit,
                        activeColor = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                    )
                }
                else -> {
                    Box(modifier = Modifier.width(64.dp)) {
                        ExpressiveWavyProgress(
                            progress = app.usageProgress,
                            color = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeWidth = 3.dp,
                            amplitude = 1.6.dp,
                            wavelength = 16.dp,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}
