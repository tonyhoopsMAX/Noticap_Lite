package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.widget.CustomWidgetSpec
import com.example.data.widget.WidgetColorTheme
import com.example.data.widget.WidgetLiveSnapshot
import com.example.data.widget.WidgetMetricFocus
import com.example.data.widget.WidgetShape
import com.example.data.widget.WidgetStateStore
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

object WidgetShapeRenderer {

    fun renderBitmap(
        spec: CustomWidgetSpec,
        snapshot: WidgetLiveSnapshot,
        overrideShape: WidgetShape? = null,
    ): Bitmap {
        val shape = overrideShape ?: spec.shape
        val width = if (shape == WidgetShape.CIRCLE) 360 else 540
        val height = 360
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.bgColorArgb
            style = Paint.Style.FILL
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            alpha = 46
            style = Paint.Style.STROKE
            strokeWidth = 5f
        }
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            style = Paint.Style.FILL
        }
        val cx = width / 2f
        val cy = height / 2f

        val path = when (shape) {
            WidgetShape.CIRCLE -> buildScallopedBadgePath(cx, cy, radius = min(width, height) * 0.44f, lobes = 12, depth = 12f)
            WidgetShape.CLOUD -> buildCloudPath(width.toFloat(), height.toFloat())
            WidgetShape.PILL_CARD -> Path().apply {
                addRoundRect(
                    RectF(18f, 30f, width - 18f, height - 30f),
                    76f,
                    76f,
                    Path.Direction.CW,
                )
            }
        }
        canvas.drawPath(path, bgPaint)
        canvas.drawPath(path, strokePaint)

        val orbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 85
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx + width * 0.18f, cy - height * 0.18f, 36f, orbPaint)

        val (primaryMetric, metricUnit) = when (spec.metricFocus) {
            WidgetMetricFocus.HELD_TODAY -> "${snapshot.heldToday}" to "held today"
            WidgetMetricFocus.ALLOWED_TODAY -> "${snapshot.allowedToday}" to "allowed today"
            WidgetMetricFocus.FOCUS_TIMER -> if (snapshot.focusActive) {
                snapshot.focusLabel to "focus left"
            } else {
                "Calm" to if (snapshot.masterEnabled) "guard on" else "paused"
            }
            WidgetMetricFocus.TOP_APP -> "${snapshot.topAppCount}" to snapshot.topAppName.take(16)
        }

        if (spec.showStatusBadge) {
            val badgeText = if (snapshot.masterEnabled) spec.title.uppercase(Locale.US) else "PAUSED"
            val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = spec.colorTheme.onAccentColorArgb
                textSize = 20f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val pillW = (badgeTextPaint.measureText(badgeText) + 38f).coerceAtMost(width * 0.72f)
            val pillTop = if (shape == WidgetShape.CLOUD) 76f else 66f
            val pillRect = RectF(cx - pillW / 2f, pillTop, cx + pillW / 2f, pillTop + 38f)
            canvas.drawRoundRect(pillRect, 19f, 19f, badgePaint)
            canvas.drawText(
                badgeText.take(18),
                cx,
                pillRect.centerY() + 7f,
                badgeTextPaint,
            )
        }

        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.accentColorArgb
            textSize = if (primaryMetric.length >= 5) 64f else 92f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(primaryMetric, cx, cy + 32f, valuePaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.onBgColorArgb
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(metricUnit, cx, cy + 72f, labelPaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = spec.colorTheme.onBgColorArgb
            alpha = 175
            textSize = 19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(spec.subtitle.take(24), cx, cy + 106f, subPaint)

        return bitmap
    }

    private fun buildScallopedBadgePath(
        cx: Float,
        cy: Float,
        radius: Float,
        lobes: Int,
        depth: Float,
    ): Path {
        val path = Path()
        val steps = 96
        for (i in 0..steps) {
            val angle = (2.0 * PI * i) / steps
            val r = radius + (sin(angle * lobes) * depth).toFloat()
            val x = cx + (cos(angle) * r).toFloat()
            val y = cy + (sin(angle) * r).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildCloudPath(width: Float, height: Float): Path {
        val path = Path()
        path.addRoundRect(RectF(54f, 118f, width - 54f, height - 48f), 92f, 92f, Path.Direction.CW)
        path.addCircle(148f, 170f, 102f, Path.Direction.CW)
        path.addCircle(width / 2f, 138f, 120f, Path.Direction.CW)
        path.addCircle(width - 148f, 170f, 102f, Path.Direction.CW)
        path.fillType = Path.FillType.WINDING
        return path
    }
}

abstract class BaseNotiCapWidgetProvider(
    private val overrideShape: WidgetShape? = null,
    private val fallbackColorTheme: WidgetColorTheme? = null,
) : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        runCatching {
            val baseSpec = WidgetStateStore.loadSpec(context)
            val spec = if (fallbackColorTheme != null && overrideShape != null) {
                baseSpec.copy(shape = overrideShape, colorTheme = fallbackColorTheme)
            } else if (overrideShape != null) {
                baseSpec.copy(shape = overrideShape)
            } else {
                baseSpec
            }
            val snapshot = WidgetStateStore.loadLiveSnapshot(context)
            val bitmap = WidgetShapeRenderer.renderBitmap(spec, snapshot, overrideShape)

            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pi = PendingIntent.getActivity(
                context,
                overrideShape?.ordinal ?: 99,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

            appWidgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_noticap_surface).apply {
                    setImageViewBitmap(R.id.widget_canvas_image, bitmap)
                    setOnClickPendingIntent(R.id.widget_root, pi)
                }
                appWidgetManager.updateAppWidget(widgetId, views)
            }
        }
    }
}

class NotiCapCircleWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = WidgetShape.CIRCLE,
    fallbackColorTheme = null,
)

class NotiCapCloudWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = WidgetShape.CLOUD,
    fallbackColorTheme = null,
)

class NotiCapCustomWidgetProvider : BaseNotiCapWidgetProvider(
    overrideShape = null,
    fallbackColorTheme = null,
)

object NotiCapWidgetUpdater {
    fun refreshAll(context: Context) {
        runCatching {
            val mgr = AppWidgetManager.getInstance(context) ?: return
            listOf(
                NotiCapCircleWidgetProvider::class.java,
                NotiCapCloudWidgetProvider::class.java,
                NotiCapCustomWidgetProvider::class.java,
            ).forEach { cls ->
                val component = ComponentName(context, cls)
                val ids = mgr.getAppWidgetIds(component)
                if (ids != null && ids.isNotEmpty()) {
                    val intent = Intent(context, cls).apply {
                        action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                        putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                    }
                    context.sendBroadcast(intent)
                }
            }
        }
    }
}

object WidgetPinHelper {
    fun pinToHomeScreen(context: Context, shape: WidgetShape?): String {
        val mgr = runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
            ?: return "Long-press your Home screen and choose Widgets → NotiCap Lite."
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || !mgr.isRequestPinAppWidgetSupported) {
            return "Long-press your Home screen and choose Widgets → NotiCap Lite."
        }
        val providerClass = when (shape) {
            WidgetShape.CIRCLE -> NotiCapCircleWidgetProvider::class.java
            WidgetShape.CLOUD -> NotiCapCloudWidgetProvider::class.java
            else -> NotiCapCustomWidgetProvider::class.java
        }
        val component = ComponentName(context, providerClass)
        val ok = runCatching { mgr.requestPinAppWidget(component, null, null) }.getOrDefault(false)
        return if (ok) {
            "Confirm the widget on your Home screen."
        } else {
            "Long-press your Home screen and pick NotiCap Lite under Widgets."
        }
    }
}
