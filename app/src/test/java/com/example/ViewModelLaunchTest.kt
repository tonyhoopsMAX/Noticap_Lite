package com.example

import android.app.Application
import android.app.Notification
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppMode
import com.example.data.CapPreset
import com.example.data.LimitWindow
import com.example.data.MainTab
import com.example.data.StatsRange
import com.example.data.db.FilterVerdict
import com.example.data.db.NotiCapRepository
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.AppThemePalette
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.viewmodel.NotiCapViewModel
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ViewModelLaunchTest {
    @Test
    fun `instantiate NotiCapViewModel and verify NotiCap Lite defaults and theme switching`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = androidx.lifecycle.ViewModelStore()
        try {
            val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
            val vm = ViewModelProvider(store, factory)[NotiCapViewModel::class.java]
            assertEquals(5, MainTab.entries.size)
            assertTrue(MainTab.entries.contains(MainTab.STATS))
            assertEquals(MainTab.HOME, vm.uiState.value.currentTab)
            assertTrue("Master filtering should default ON", vm.uiState.value.masterEnabled)
            assertEquals(StatsRange.WEEK, vm.uiState.value.statsRange)
            assertEquals(AppLanguage.ENGLISH, vm.uiState.value.appLanguage)
            assertEquals(AppFontStyle.SPACE_GROTESK, vm.uiState.value.appFontStyle)
            assertEquals(AppThemePalette.OBSIDIAN, vm.uiState.value.themePalette)
            assertEquals(ThemeMode.SYSTEM, vm.uiState.value.themeMode)
            assertTrue(vm.uiState.value.inAppSoundsEnabled)
            assertTrue(vm.uiState.value.floatingNavBarEnabled)
            assertTrue(vm.uiState.value.navBarBlurEnabled)

            vm.setThemePalette(AppThemePalette.FOREST)
            assertEquals(AppThemePalette.FOREST, vm.uiState.value.themePalette)

            vm.setThemePalette(AppThemePalette.AMBER)
            assertEquals(AppThemePalette.AMBER, vm.uiState.value.themePalette)

            vm.setThemeMode(ThemeMode.LIGHT)
            assertEquals(ThemeMode.LIGHT, vm.uiState.value.themeMode)

            vm.setStatsRange(StatsRange.TODAY)
            assertEquals(StatsRange.TODAY, vm.uiState.value.statsRange)
        } finally {
            store.clear()
        }
    }

    @Test
    fun `widget spec round trips json and renders all offline lite shapes`() {
        val original = com.example.data.widget.CustomWidgetSpec(
            title = "Forest Guard",
            subtitle = "Zero bloat",
            shape = com.example.data.widget.WidgetShape.CLOUD,
            metricFocus = com.example.data.widget.WidgetMetricFocus.ALLOWED_TODAY,
            colorTheme = com.example.data.widget.WidgetColorTheme.FOREST_SAGE,
            showStatusBadge = true,
        )
        val restored = com.example.data.widget.CustomWidgetSpec.fromJson(original.toJson())
        assertEquals(original, restored)

        val snap = com.example.data.widget.WidgetLiveSnapshot(
            heldToday = 14,
            allowedToday = 9,
            focusActive = false,
            masterEnabled = true,
        )
        com.example.data.widget.WidgetShape.entries.forEach { shape ->
            val bmp = com.example.widget.WidgetShapeRenderer.renderBitmap(restored, snap, overrideShape = shape)
            assertTrue(bmp.width > 0 && bmp.height > 0)
            bmp.recycle()
        }
    }

    @Test
    fun `presets apply caps cleanly while preserving banking unlimited and Android 15 OTP fail-open`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        repo.ensureRuleExists("com.instagram.android", 3, LimitWindow.DAY)
        repo.ensureRuleExists("com.example.mybank", 3, LimitWindow.DAY)
        val smsRule = repo.ensureRuleExists("com.google.android.apps.messaging", 3, LimitWindow.DAY)

        repo.applyCapPreset(CapPreset.MINIMAL)
        val updatedSocial = repo.dao.getRule("com.instagram.android")!!
        val updatedBank = repo.dao.getRule("com.example.mybank")!!
        assertEquals(1, updatedSocial.limitCount)
        assertEquals(AppMode.UNLIMITED.name, updatedBank.modeName)
        assertTrue(updatedBank.alwaysAllowAll)

        repo.applyCapPreset(CapPreset.WEEKEND)
        repo.applyCapPreset(CapPreset.TRAVEL)

        repo.dao.upsertRule(smsRule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))
        val redactedDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_redacted_1",
            packageName = "com.google.android.apps.messaging",
            sender = "Bank",
            preview = "Sensitive notification content hidden",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = true,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, redactedDecision.verdict)

        val smsOtpDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_sms_otp_2",
            packageName = "com.google.android.apps.messaging",
            sender = "Alert",
            preview = "Your verification code is 492811",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, smsOtpDecision.verdict)

        val passkeyDecision = repo.evaluateIncomingNotification(
            sbnKey = "sbn_passkey_3",
            packageName = "com.google.android.apps.messaging",
            sender = "Security",
            preview = "2FA passkey sign-in request approved",
            category = Notification.CATEGORY_MESSAGE,
            isSensitiveRedacted = false,
            isDefaultSmsApp = true,
        )
        assertEquals(FilterVerdict.EXCEPTION, passkeyDecision.verdict)
    }

    @Test
    fun `first then hold mode allows initial alert and holds subsequent repeats`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val rule = repo.ensureRuleExists("com.whatsapp", 1, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(modeName = AppMode.FIRST_THEN_HOLD.name))

        val firstAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_1",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Hello there!",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.ALLOW, firstAlert.verdict)

        val secondAlert = repo.evaluateIncomingNotification(
            sbnKey = "sbn_wa_2",
            packageName = "com.whatsapp",
            sender = "Alice",
            preview = "Are you free today?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, secondAlert.verdict)
    }

    @Test
    fun `temporary pass bypasses cap while active and returns to cap after expiry`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.ubercab"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(modeName = AppMode.MANUAL.name, limitCount = 0, repeatBreakthroughEnabled = false))

        val heldBefore = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_1",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver approaching",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldBefore.verdict)

        repo.grantTemporaryPass(pkg, System.currentTimeMillis() + 1800000L)
        val allowedDuringPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_2",
            packageName = pkg,
            sender = "Uber",
            preview = "Driver has arrived!",
            category = null,
        )
        assertEquals(FilterVerdict.EXCEPTION, allowedDuringPass.verdict)
        assertEquals("Temporary Pass active", allowedDuringPass.exceptionReason)

        repo.grantTemporaryPass(pkg, 0L)
        val heldAfterPass = repo.evaluateIncomingNotification(
            sbnKey = "sbn_uber_3",
            packageName = pkg,
            sender = "Uber",
            preview = "Rate your ride",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, heldAfterPass.verdict)
    }

    @Test
    fun `channel cap targets noisy group chat while leaving global app untouched`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.slack"
        val rule = repo.ensureRuleExists(pkg, 10, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 10, modeName = AppMode.MANUAL.name))

        repo.upsertChannelCap(
            packageName = pkg,
            channelName = "#random",
            limitCount = 1,
            window = LimitWindow.DAY,
            mode = AppMode.MANUAL,
        )

        val firstRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_1",
            packageName = pkg,
            sender = "Bob",
            preview = "Look at this meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.ALLOW, firstRandom.verdict)

        val secondRandom = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_2",
            packageName = pkg,
            sender = "Charlie",
            preview = "Haha nice meme",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#random",
        )
        assertEquals(FilterVerdict.HOLD, secondRandom.verdict)

        val urgentWork = repo.evaluateIncomingNotification(
            sbnKey = "sbn_slack_3",
            packageName = pkg,
            sender = "Boss",
            preview = "Deployment ready for review",
            category = Notification.CATEGORY_MESSAGE,
            channelTag = "#urgent-work",
        )
        assertEquals(FilterVerdict.ALLOW, urgentWork.verdict)
    }

    @Test
    fun `repeat breakthrough lets 3 rapid messages within 10 minutes pass through cap`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.telegram.messenger"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name, priorityKeywordsCsv = "", repeatBreakthroughEnabled = true))

        val m1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_1",
            packageName = pkg,
            sender = "Mom",
            preview = "Where are you right now?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m1.verdict)

        val m2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_2",
            packageName = pkg,
            sender = "Mom",
            preview = "Are you at home?",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.HOLD, m2.verdict)

        val m3 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_tg_3",
            packageName = pkg,
            sender = "Mom",
            preview = "Please check your messages",
            category = Notification.CATEGORY_MESSAGE,
        )
        assertEquals(FilterVerdict.EXCEPTION, m3.verdict)
        assertEquals("Repeat breakthrough (3+ in 10m)", m3.exceptionReason)
    }

    @Test
    fun `duplicate collapsing increments count for identical alerts on same day`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = NotiCapRepository(app)

        val pkg = "com.food.delivery"
        val rule = repo.ensureRuleExists(pkg, 0, LimitWindow.DAY)
        repo.dao.upsertRule(rule.copy(limitCount = 0, modeName = AppMode.MANUAL.name))

        val d1 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_1",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d1.verdict)

        val d2 = repo.evaluateIncomingNotification(
            sbnKey = "sbn_food_2",
            packageName = pkg,
            sender = "FoodApp",
            preview = "Your order is being prepared",
            category = null,
        )
        assertEquals(FilterVerdict.HOLD, d2.verdict)

        val heldEvents = repo.dao.getHeldEventsOnce()
        val collapsed = heldEvents.firstOrNull { it.packageName == pkg }
        assertNotNull(collapsed)
        assertEquals(2, collapsed!!.duplicateCount)
    }
}
