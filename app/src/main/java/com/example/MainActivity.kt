package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.CapPreviewSummary
import com.example.data.MainTab
import com.example.data.NotiCapUiState
import com.example.ui.components.FloatingToastPill
import com.example.ui.components.FreshSplashOverlay
import com.example.ui.components.GuideHandbookSheet
import com.example.ui.components.HeadsUpNotificationBanner
import com.example.ui.components.IndieTermsSheet
import com.example.ui.components.NotiCapBottomBar
import com.example.ui.components.RuleTestSheet
import com.example.ui.screens.AppDetailScreen
import com.example.ui.screens.AppVersionScreen
import com.example.ui.screens.AppsScreen
import com.example.ui.screens.HeldScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.MetricsScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.NotiCapTheme
import com.example.viewmodel.NotiCapViewModel
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: NotiCapViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            NotiCapTheme(
                themePalette = state.themePalette,
                themeMode = state.themeMode,
                appLanguage = state.appLanguage,
                fontStyle = state.appFontStyle,
            ) {
                NotiCapLiteRoot(viewModel = viewModel, state = state)
            }
        }
    }
}

@Composable
private fun NotiCapLiteRoot(
    viewModel: NotiCapViewModel,
    state: NotiCapUiState,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val activityContext = LocalContext.current
    val selectedApp = state.selectedAppId?.let { id -> state.apps.find { it.id == id } }
    var showGuideSheet by rememberSaveable { mutableStateOf(false) }
    var showTermsSheet by rememberSaveable { mutableStateOf(false) }
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val scope = rememberCoroutineScope()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDevicePermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val json = viewModel.exportBackupJson()
                val ok = runCatching {
                    activityContext.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    true
                }.getOrDefault(false)
                viewModel.showToast(if (ok) "Backup saved locally" else "Could not write backup file")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val text = runCatching {
                    activityContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (text.isNullOrBlank()) {
                    viewModel.showToast("Could not read backup file")
                } else {
                    val count = runCatching { viewModel.importBackupJson(text) }.getOrDefault(-1)
                    viewModel.showToast(if (count >= 0) "Restored $count app rules" else "Invalid backup file")
                }
            }
        }
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        viewModel.onPostNotificationPermissionResult(granted)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (state.showOnboarding) {
            OnboardingScreen(
                step = state.onboardingStep,
                checklist = state.checklist,
                hyperOsProfile = state.hyperOsProfile,
                activePreset = state.activePreset,
                onApplyPreset = viewModel::applyCapPreset,
                onOpenGuide = { showGuideSheet = true },
                onSetStep = viewModel::setOnboardingStep,
                onToggleChecklist = viewModel::toggleChecklistItem,
                onSetHyperOsProfile = viewModel::setHyperOsProfile,
                onRequestPostNotifPermission = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        viewModel.toggleChecklistItem("postNotifications")
                    }
                },
                onFinish = viewModel::completeOnboarding,
            )
        } else {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                bottomBar = {
                    if (selectedApp == null && !state.showAppVersionScreen) {
                        NotiCapBottomBar(
                            currentTab = state.currentTab,
                            heldCount = state.totalHeldToday,
                            hasMissingPermission = state.hasMissingRequiredPermission || !state.serviceRunning,
                            floating = state.floatingNavBarEnabled,
                            blurEnabled = state.navBarBlurEnabled,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (state.showAppVersionScreen) {
                        AppVersionScreen(
                            onBack = { viewModel.setAppVersionScreenOpen(false) },
                        )
                    } else {
                        AnimatedContent(
                            targetState = selectedApp,
                            transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                            contentKey = { it?.id },
                            label = "app_detail_nav",
                        ) { activeDetailApp ->
                            if (activeDetailApp != null) {
                                val capPreview by produceState<CapPreviewSummary?>(
                                    initialValue = null,
                                    activeDetailApp.id,
                                    activeDetailApp.mode,
                                    activeDetailApp.limit,
                                    activeDetailApp.window,
                                ) {
                                    value = viewModel.computeCapPreview(
                                        activeDetailApp.id,
                                        activeDetailApp.mode,
                                        activeDetailApp.limit,
                                        activeDetailApp.window,
                                    )
                                }
                                val recentSenders by produceState<List<String>>(
                                    initialValue = emptyList(),
                                    activeDetailApp.id,
                                ) {
                                    value = viewModel.getRecentSendersForApp(activeDetailApp.id)
                                }

                                AppDetailScreen(
                                    app = activeDetailApp,
                                    learningPeriodDays = 7,
                                    channelCaps = state.channelCaps.filter { it.packageName == activeDetailApp.id },
                                    recentSenders = recentSenders,
                                    capPreview = capPreview,
                                    onBack = viewModel::closeAppDetail,
                                    onModeChange = { viewModel.updateAppMode(activeDetailApp.id, it) },
                                    onLimitChange = { viewModel.updateAppLimit(activeDetailApp.id, it) },
                                    onWindowChange = { viewModel.updateAppWindow(activeDetailApp.id, it) },
                                    onOverflowChange = { viewModel.updateAppOverflow(activeDetailApp.id, it) },
                                    onGrantTempPass = { untilMs -> viewModel.grantTemporaryPass(activeDetailApp.id, untilMs) },
                                    onUpsertChannelCap = { channelName, limit, window, mode ->
                                        viewModel.upsertChannelCap(activeDetailApp.id, channelName, limit, window, mode)
                                    },
                                    onDeleteChannelCap = viewModel::deleteChannelCap,
                                    onToggleRepeatBreakthrough = { viewModel.toggleAppRepeatBreakthrough(activeDetailApp.id, it) },
                                    onAddVip = { viewModel.addVipContact(activeDetailApp.id, it) },
                                    onRemoveVip = { viewModel.removeVipContact(activeDetailApp.id, it) },
                                    onAddKeyword = { viewModel.addPriorityKeyword(activeDetailApp.id, it) },
                                    onRemoveKeyword = { viewModel.removePriorityKeyword(activeDetailApp.id, it) },
                                    onToggleQuiet = { viewModel.toggleQuietSchedule(activeDetailApp.id, it) },
                                    onUpdateQuietHours = { start, end ->
                                        viewModel.updateQuietScheduleHours(activeDetailApp.id, start, end)
                                    },
                                    onAcceptSuggestion = {},
                                    onResetLearning = {},
                                )
                            } else {
                                AnimatedContent(
                                    targetState = state.currentTab,
                                    transitionSpec = { fadeIn(tween(140)) togetherWith fadeOut(tween(100)) },
                                    label = "main_tab",
                                ) { tab ->
                                    when (tab) {
                                        MainTab.HOME -> HomeScreen(
                                            state = state,
                                            countdownText = viewModel.formatFocusCountdown(state.focusSecondsRemaining),
                                            onToggleMaster = viewModel::toggleMaster,
                                            onStartFocus = viewModel::startFocus,
                                            onStopFocus = viewModel::stopFocus,
                                            onFixService = viewModel::fixServiceHealth,
                                            onOpenNotificationAccess = viewModel::openNotificationAccessSettings,
                                            onRequestPostNotifPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    viewModel.toggleChecklistItem("postNotifications")
                                                }
                                            },
                                            onOpenBatterySettings = { viewModel.toggleChecklistItem("battery") },
                                            onOpenAppDetail = viewModel::openAppDetail,
                                            onViewHeld = { viewModel.selectTab(MainTab.HELD) },
                                            onViewAllApps = { viewModel.selectTab(MainTab.APPS) },
                                            onOpenStats = { viewModel.selectTab(MainTab.STATS) },
                                            onRunHealthCheck = viewModel::runLiveHealthCheck,
                                            onExtendFocus = { viewModel.extendFocus(15) },
                                        )
                                        MainTab.APPS -> AppsScreen(
                                            state = state,
                                            onSearchChange = viewModel::updateSearchQuery,
                                            onFilterChange = viewModel::setAppsFilter,
                                            onOpenAppDetail = viewModel::openAppDetail,
                                            onToggleBulkSelect = viewModel::toggleBulkSelect,
                                            onClearBulkSelection = viewModel::clearBulkSelection,
                                            onApplyBulkRule = viewModel::applyBulkRule,
                                            onGrantTempPass = viewModel::grantTemporaryPass,
                                            onApplyPreset = viewModel::applyCapPreset,
                                            onSyncApps = viewModel::resyncInstalledApps,
                                            onFixService = viewModel::fixServiceHealth,
                                            onUpdateAppMode = viewModel::updateAppMode,
                                            onUpdateAppLimit = viewModel::updateAppLimit,
                                            onUpdateAppWindow = viewModel::updateAppWindow,
                                            onUpdateAppOverflow = viewModel::updateAppOverflow,
                                            onToggleAppQuiet = viewModel::toggleQuietSchedule,
                                        )
                                        MainTab.HELD -> HeldScreen(
                                            state = state,
                                            onOpen = { notifId ->
                                                viewModel.openHeldNotification(
                                                    id = notifId,
                                                    preferExactIntent = true,
                                                    removeFromHeld = true,
                                                    launcherContext = activityContext,
                                                )
                                            },
                                            onDelete = viewModel::deleteHeldNotification,
                                            onAlwaysAllowSender = viewModel::alwaysAllowSender,
                                            onClearAll = viewModel::clearAllHeld,
                                            onClearApp = viewModel::clearHeldForApp,
                                            onFixService = viewModel::fixServiceHealth,
                                            onOpenWithApp = { id, preferExact, removeAfter, ctx ->
                                                viewModel.openHeldNotification(
                                                    id = id,
                                                    preferExactIntent = preferExact,
                                                    removeFromHeld = removeAfter,
                                                    launcherContext = ctx,
                                                )
                                            },
                                            onOpenAppSettings = viewModel::openOriginatingAppSettings,
                                            onOpenUrl = viewModel::openHeldNotificationUrl,
                                            onCopiedText = viewModel::notifyCopiedNotificationText,
                                            onTogglePin = viewModel::toggleHeldPin,
                                            onSnooze1h = viewModel::snoozeHeldOneHour,
                                            onToggleRead = viewModel::toggleHeldRead,
                                            onMarkAllRead = viewModel::markAllHeldRead,
                                            onAllowOnce = { id -> viewModel.allowHeldOnce(id, activityContext) },
                                            onResume30mForApp = viewModel::resumeAppFor30Min,
                                            onRaiseCapForApp = viewModel::raiseAppCapPlusOne,
                                            onCapChannel = { pkg, channelName, limit, window, mode ->
                                                viewModel.upsertChannelCap(pkg, channelName, limit, window, mode)
                                            },
                                        )
                                        MainTab.STATS -> MetricsScreen(
                                            state = state,
                                            onSelectRange = viewModel::setStatsRange,
                                            onOpenApp = viewModel::openAppDetail,
                                            onExportCsv = viewModel::exportStatsCsv,
                                            onExportJson = viewModel::exportStatsJson,
                                            onShowMessage = viewModel::showToast,
                                        )
                                        MainTab.SETTINGS -> SettingsScreen(
                                            state = state,
                                            onUpdateGlobalDefault = viewModel::updateGlobalDefault,
                                            onApplyGlobalToManual = viewModel::applyGlobalDefaultToManualApps,
                                            onApplyPreset = viewModel::applyCapPreset,
                                            onSetRepeatBreakthrough = viewModel::setGlobalRepeatBreakthrough,
                                            onSetAutoPurgeDays = viewModel::setAutoPurgeDays,
                                            onSetHyperOsProfile = viewModel::setHyperOsProfile,
                                            onToggleChecklist = viewModel::toggleChecklistItem,
                                            onRequestPostNotifPermission = {
                                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                                    postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                                } else {
                                                    viewModel.toggleChecklistItem("postNotifications")
                                                }
                                            },
                                            onOpenOemBatterySaver = viewModel::openOemBatterySaver,
                                            onOpenRuleTester = { viewModel.setDemoSheetOpen(true) },
                                            onReplayOnboarding = viewModel::replayOnboarding,
                                            onOpenGuide = { showGuideSheet = true },
                                            onOpenTerms = { showTermsSheet = true },
                                            onSetSmartDigest = viewModel::setSmartDigestEnabled,
                                            onExportBackup = { exportBackupLauncher.launch("noticap_lite_backup.json") },
                                            onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                                            onOpenAppVersion = { viewModel.setAppVersionScreenOpen(true) },
                                            onSelectLanguage = viewModel::setAppLanguage,
                                            onSelectFontStyle = viewModel::setAppFontStyle,
                                            onSelectThemePalette = viewModel::setThemePalette,
                                            onSelectThemeMode = viewModel::setThemeMode,
                                            onSetInAppSounds = viewModel::setInAppSoundsEnabled,
                                            onSetFloatingNavBar = viewModel::setFloatingNavBarEnabled,
                                            onSetNavBarBlur = viewModel::setNavBarBlurEnabled,
                                            onPinWidget = viewModel::pinWidgetToHomeScreen,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        HeadsUpNotificationBanner(
            banner = state.activeBanner,
            onOpen = { viewModel.interactWithBanner(opened = true) },
            onDismiss = { viewModel.interactWithBanner(opened = false) },
            onClose = viewModel::dismissBanner,
        )

        FloatingToastPill(
            toast = state.toast,
            onAction = {
                if (state.toast?.isUndoClearHeld == true) {
                    viewModel.undoClearHeld()
                } else {
                    viewModel.dismissToast()
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = if (state.showOnboarding || selectedApp != null) 28.dp else 104.dp),
        )

        if (state.isDemoSheetOpen) {
            RuleTestSheet(
                apps = state.apps,
                onDismiss = { viewModel.setDemoSheetOpen(false) },
                onSendTestNotifications = viewModel::sendTestNotifications,
                onRecordSignal = viewModel::simulateUserSignal,
            )
        }

        if (showGuideSheet) {
            GuideHandbookSheet(
                onDismiss = { showGuideSheet = false },
                onOpenTerms = {
                    showGuideSheet = false
                    showTermsSheet = true
                },
            )
        }

        if (showTermsSheet) {
            IndieTermsSheet(
                onDismiss = { showTermsSheet = false },
                showAcceptAction = false,
                onAccept = { showTermsSheet = false },
            )
        }

        if (showSplash) {
            FreshSplashOverlay(onFinished = { showSplash = false })
        }
    }
}
