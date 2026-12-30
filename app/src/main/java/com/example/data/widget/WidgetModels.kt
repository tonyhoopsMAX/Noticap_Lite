package com.example.data.widget

import android.content.Context
import org.json.JSONObject

enum class WidgetShape(val label: String, val subtitle: String) {
    CIRCLE("Circle", "Compact rounded badge widget"),
    CLOUD("Cloud", "Soft scalloped cloud silhouette"),
    PILL_CARD("Pill Card", "Rounded glance card"),
}

enum class WidgetMetricFocus(val label: String) {
    HELD_TODAY("Held today"),
    ALLOWED_TODAY("Allowed today"),
    FOCUS_TIMER("Focus status"),
    TOP_APP("Noisiest app"),
}

enum class WidgetColorTheme(
    val label: String,
    val bgColorArgb: Int,
    val accentColorArgb: Int,
    val onBgColorArgb: Int,
    val onAccentColorArgb: Int,
) {
    OCEAN_TEAL(
        label = "Obsidian Teal",
        bgColorArgb = 0xFFCFEEF5.toInt(),
        accentColorArgb = 0xFF0E7490.toInt(),
        onBgColorArgb = 0xFF003240.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    FOREST_SAGE(
        label = "Forest Sage",
        bgColorArgb = 0xFFCDEEE0.toInt(),
        accentColorArgb = 0xFF1B7A54.toInt(),
        onBgColorArgb = 0xFF00321F.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
    WARM_AMBER(
        label = "Warm Amber",
        bgColorArgb = 0xFFFFE4C4.toInt(),
        accentColorArgb = 0xFFB45309.toInt(),
        onBgColorArgb = 0xFF3E1900.toInt(),
        onAccentColorArgb = 0xFFFFFFFF.toInt(),
    ),
}

data class CustomWidgetSpec(
    val title: String = "Held Quietly",
    val subtitle: String = "NotiCap Lite",
    val shape: WidgetShape = WidgetShape.CLOUD,
    val metricFocus: WidgetMetricFocus = WidgetMetricFocus.HELD_TODAY,
    val colorTheme: WidgetColorTheme = WidgetColorTheme.OCEAN_TEAL,
    val showStatusBadge: Boolean = true,
) {
    fun toJson(): String = JSONObject().apply {
        put("title", title)
        put("subtitle", subtitle)
        put("shape", shape.name)
        put("metricFocus", metricFocus.name)
        put("colorTheme", colorTheme.name)
        put("showStatusBadge", showStatusBadge)
    }.toString()

    companion object {
        fun fromJson(raw: String?): CustomWidgetSpec {
            if (raw.isNullOrBlank()) return CustomWidgetSpec()
            return runCatching {
                val obj = JSONObject(raw)
                CustomWidgetSpec(
                    title = obj.optString("title").ifBlank { "Held Quietly" }.take(28),
                    subtitle = obj.optString("subtitle").ifBlank { "NotiCap Lite" }.take(36),
                    shape = WidgetShape.entries.firstOrNull { it.name == obj.optString("shape") } ?: WidgetShape.CLOUD,
                    metricFocus = WidgetMetricFocus.entries.firstOrNull { it.name == obj.optString("metricFocus") }
                        ?: WidgetMetricFocus.HELD_TODAY,
                    colorTheme = WidgetColorTheme.entries.firstOrNull { it.name == obj.optString("colorTheme") }
                        ?: WidgetColorTheme.OCEAN_TEAL,
                    showStatusBadge = obj.optBoolean("showStatusBadge", true),
                )
            }.getOrDefault(CustomWidgetSpec())
        }
    }
}

data class WidgetLiveSnapshot(
    val heldToday: Int = 0,
    val allowedToday: Int = 0,
    val focusActive: Boolean = false,
    val focusLabel: String = "Ready",
    val topAppName: String = "All quiet",
    val topAppCount: Int = 0,
    val masterEnabled: Boolean = true,
)

/**
 * Lightweight SharedPreferences bridge so Android home screen AppWidgets can
 * render fresh offline counts without starting the full UI process.
 */
object WidgetStateStore {
    private const val PREFS_NAME = "noticap_widget_state"
    private const val KEY_SPEC_JSON = "spec_json"
    private const val KEY_HELD = "held_today"
    private const val KEY_ALLOWED = "allowed_today"
    private const val KEY_FOCUS_ACTIVE = "focus_active"
    private const val KEY_FOCUS_LABEL = "focus_label"
    private const val KEY_TOP_APP = "top_app_name"
    private const val KEY_TOP_COUNT = "top_app_count"
    private const val KEY_MASTER = "master_enabled"

    fun saveSpec(context: Context, spec: CustomWidgetSpec) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_SPEC_JSON, spec.toJson())
                .apply()
        }
    }

    fun loadSpec(context: Context): CustomWidgetSpec {
        val raw = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SPEC_JSON, null)
        }.getOrNull()
        return CustomWidgetSpec.fromJson(raw)
    }

    fun saveLiveSnapshot(context: Context, snapshot: WidgetLiveSnapshot) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putInt(KEY_HELD, snapshot.heldToday)
                .putInt(KEY_ALLOWED, snapshot.allowedToday)
                .putBoolean(KEY_FOCUS_ACTIVE, snapshot.focusActive)
                .putString(KEY_FOCUS_LABEL, snapshot.focusLabel)
                .putString(KEY_TOP_APP, snapshot.topAppName)
                .putInt(KEY_TOP_COUNT, snapshot.topAppCount)
                .putBoolean(KEY_MASTER, snapshot.masterEnabled)
                .apply()
        }
    }

    fun loadLiveSnapshot(context: Context): WidgetLiveSnapshot {
        return runCatching {
            val p = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            WidgetLiveSnapshot(
                heldToday = p.getInt(KEY_HELD, 0),
                allowedToday = p.getInt(KEY_ALLOWED, 0),
                focusActive = p.getBoolean(KEY_FOCUS_ACTIVE, false),
                focusLabel = p.getString(KEY_FOCUS_LABEL, "Ready") ?: "Ready",
                topAppName = p.getString(KEY_TOP_APP, "All quiet") ?: "All quiet",
                topAppCount = p.getInt(KEY_TOP_COUNT, 0),
                masterEnabled = p.getBoolean(KEY_MASTER, true),
            )
        }.getOrDefault(WidgetLiveSnapshot())
    }
}
