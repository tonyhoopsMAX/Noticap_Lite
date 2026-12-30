package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CapPreset
import com.example.data.HyperOsProfile
import com.example.data.KeepAliveChecklist
import com.example.ui.components.GuideMiniDiagramCard
import com.example.ui.theme.LocalSemanticColors

@Composable
fun OnboardingScreen(
    step: Int,
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    activePreset: CapPreset?,
    onApplyPreset: (CapPreset) -> Unit,
    onOpenGuide: () -> Unit,
    onSetStep: (Int) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onFinish: () -> Unit,
) {
    val totalSteps = 3
    val clampedStep = step.coerceIn(0, totalSteps - 1)

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            // Top bar: brand + step counter
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Image(
                        painter = painterResource(R.drawable.ic_noticap_lite_fg),
                        contentDescription = "NotiCap Lite",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )
                    Text(
                        text = "NotiCap Lite",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "Step ${clampedStep + 1} of $totalSteps",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Lightweight flat progress indicator
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(totalSteps) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (idx <= clampedStep) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            AnimatedContent(
                targetState = clampedStep,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "lite_onboarding_step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (activeStep) {
                        0 -> WelcomePresetStep(
                            activePreset = activePreset,
                            onApplyPreset = onApplyPreset,
                        )
                        1 -> PermissionStep(
                            isDone = checklist.notificationAccess,
                            onEnable = { onToggleChecklist("notificationAccess") },
                        )
                        2 -> BatteryGuideStep(
                            checklist = checklist,
                            hyperOsProfile = hyperOsProfile,
                            onSetHyperOsProfile = onSetHyperOsProfile,
                            onToggleChecklist = onToggleChecklist,
                            onRequestPostNotifPermission = onRequestPostNotifPermission,
                            onOpenGuide = onOpenGuide,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (clampedStep > 0) {
                    OutlinedButton(
                        onClick = { onSetStep(clampedStep - 1) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_back_button"),
                    ) {
                        Text("Back")
                    }
                }
                Button(
                    onClick = {
                        if (clampedStep < totalSteps - 1) onSetStep(clampedStep + 1) else onFinish()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_next_button"),
                ) {
                    Text(
                        text = when {
                            clampedStep == totalSteps - 1 -> "Start using NotiCap Lite"
                            clampedStep == 1 && !checklist.notificationAccess -> "Continue anyway"
                            else -> "Continue"
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun WelcomePresetStep(
    activePreset: CapPreset?,
    onApplyPreset: (CapPreset) -> Unit,
) {
    Text(
        text = "Fewer interruptions, zero bloat",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "Set a simple cap per app. Important alerts still ring, and everything extra waits quietly inside your Held inbox.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    GuideMiniDiagramCard()

    Text(
        text = "Pick a starter style (you can tweak any app later)",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.padding(top = 4.dp),
    )

    CapPreset.entries.forEach { preset ->
        val selected = activePreset == preset
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onApplyPreset(preset) }
                .testTag("onboarding_preset_${preset.name.lowercase()}"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = preset.tagline,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionStep(
    isDone: Boolean,
    onEnable: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Text(
        text = "Turn on Notification Access",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "This is the one Android permission NotiCap Lite needs to count alerts per app and hold noisy extras quietly.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.Security,
                    contentDescription = null,
                    tint = if (isDone) semantic.allowed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDone) "Notification Access is enabled" else "Notification Access needed",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = if (isDone) {
                            "You're ready to move to the final step."
                        } else {
                            "Tap below, find NotiCap Lite, and toggle Allow."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onEnable,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_enable_listener_button"),
            ) {
                Text(if (isDone) "Open settings again" else "Open Notification Access")
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = semantic.allowedContainer.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Shield,
                contentDescription = null,
                tint = semantic.allowed,
                modifier = Modifier.size(20.dp),
            )
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "100% private & offline",
                    style = MaterialTheme.typography.titleSmall,
                    color = semantic.onAllowedContainer,
                )
                Text(
                    text = "NotiCap Lite has no internet permission. Calls, alarms, banking apps, and detected OTP codes stay unprotected by default.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.onAllowedContainer.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun BatteryGuideStep(
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenGuide: () -> Unit,
) {
    Text(
        text = "Keep NotiCap Lite alive",
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "Some phones pause background apps to save battery. Pick your phone brand so we show the right tip.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HyperOsProfile.entries.forEach { profile ->
            val selected = profile == hyperOsProfile
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSetHyperOsProfile(profile) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.BatteryChargingFull,
                        contentDescription = null,
                        tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = profile.label,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = profile.batterySubtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }

    OutlinedButton(
        onClick = { onToggleChecklist("battery") },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("onboarding_battery_button"),
    ) {
        Text(if (checklist.batteryNoRestrictions) "Battery unrestricted (tap to check)" else "Allow unrestricted battery")
    }

    if (hyperOsProfile.supportsAutostartSetting) {
        OutlinedButton(
            onClick = { onToggleChecklist("autostart") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(hyperOsProfile.autostartTitle)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        TextButton(
            onClick = onRequestPostNotifPermission,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Allow digest alerts")
        }
        TextButton(
            onClick = onOpenGuide,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Text("Read 3-page guide")
        }
    }
}
