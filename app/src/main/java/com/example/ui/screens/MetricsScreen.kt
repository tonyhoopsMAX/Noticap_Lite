package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppAlertStat
import com.example.data.DailyStat
import com.example.data.ManagedApp
import com.example.data.NotiCapUiState
import com.example.data.StatsRange
import com.example.ui.components.AppIconBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.LocalSemanticColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.ceil

@Composable
fun MetricsScreen(
    state: NotiCapUiState,
    onSelectRange: (StatsRange) -> Unit,
    onOpenApp: (String) -> Unit,
    onExportCsv: () -> String,
    onExportJson: () -> String,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val semantic = LocalSemanticColors.current

    val csvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(onExportCsv().toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                }
                onShowMessage(if (ok) "CSV stats saved" else "Couldn't save CSV")
            }
        }
    }

    val jsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(onExportJson().toByteArray(Charsets.UTF_8))
                        } != null
                    }.getOrDefault(false)
                }
                onShowMessage(if (ok) "JSON stats saved" else "Couldn't save JSON")
            }
        }
    }

    val weekStats = remember(state.dailyStats) {
        if (state.dailyStats.size == 7) state.dailyStats
        else List(7) { idx ->
            DailyStat(
                dayLabel = if (idx == 6) "Today" else "D-${6 - idx}",
                allowed = 0,
                held = 0,
            )
        }
    }
    var selectedDayIndex by remember(weekStats.size) { mutableIntStateOf(weekStats.lastIndex.coerceAtLeast(0)) }
    val clampedDayIndex = selectedDayIndex.coerceIn(0, (weekStats.size - 1).coerceAtLeast(0))

    val totalAllowed7d = remember(weekStats) { weekStats.sumOf { it.allowed } }
    val totalHeld7d = remember(weekStats) { weekStats.sumOf { it.held } }
    val total7d = totalAllowed7d + totalHeld7d
    val quietRate7d = if (total7d == 0) 0 else ((totalHeld7d.toFloat() / total7d.toFloat()) * 100f).toInt()

    val appMap = remember(state.apps) { state.apps.associateBy { it.id } }
    val displayedApps = when (state.statsRange) {
        StatsRange.TODAY -> state.appStatsToday
        StatsRange.WEEK -> state.appStatsWeek
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("stats_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Stats",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Clear 7-day breakdown of allowed vs held alerts",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        // 7-day summary hero card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Last 7 days",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (total7d == 0) {
                                    "Waiting for alerts"
                                } else {
                                    "$quietRate7d% kept quiet"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (total7d == 0) {
                                    "Once notifications arrive, you'll see held vs allowed totals here."
                                } else {
                                    "$totalHeld7d held quietly out of $total7d total notifications."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Insights,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Simple horizontal dual-color proportion bar
                    DualProportionBar(
                        allowed = totalAllowed7d,
                        held = totalHeld7d,
                        allowedColor = semantic.allowed,
                        heldColor = semantic.held,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        heightDp = 12,
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatMiniPill(
                            label = "Held",
                            count = totalHeld7d,
                            dotColor = semantic.held,
                            containerColor = semantic.heldContainer,
                            contentColor = semantic.onHeldContainer,
                            modifier = Modifier.weight(1f),
                        )
                        StatMiniPill(
                            label = "Allowed",
                            count = totalAllowed7d,
                            dotColor = semantic.allowed,
                            containerColor = semantic.allowedContainer,
                            contentColor = semantic.onAllowedContainer,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        // Interactive 7-day stacked bar chart
        item {
            SevenDayBarChartCard(
                days = weekStats,
                selectedIndex = clampedDayIndex,
                onSelectDay = { selectedDayIndex = it },
                allowedColor = semantic.allowed,
                heldColor = semantic.held,
            )
        }

        // Per-app breakdown header with Today / 7 Days toggle
        item {
            SectionHeader(
                title = "By app",
                subtitle = "Compare held vs allowed alerts per app",
                trailing = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        StatsRange.entries.forEach { range ->
                            val selected = state.statsRange == range
                            Surface(
                                onClick = { onSelectRange(range) },
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("stats_range_${range.name.lowercase()}"),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                ) {
                                    Text(
                                        text = range.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                }
                            }
                        }
                    }
                },
            )
        }

        if (displayedApps.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No app activity yet",
                    subtitle = "Use Rule Tester in Settings or wait for incoming notifications to see each app's held vs allowed bar.",
                )
            }
        } else {
            items(displayedApps, key = { "${state.statsRange.name}_${it.packageName}" }) { stat ->
                AppStatRowCard(
                    stat = stat,
                    app = appMap[stat.packageName],
                    allowedColor = semantic.allowed,
                    heldColor = semantic.held,
                    onClick = { onOpenApp(stat.packageName) },
                )
            }
        }

        // Free offline CSV / JSON export
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Export stats locally",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Save your 7-day Held vs Allowed report directly to your phone. No internet needed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { csvLauncher.launch("noticap_lite_stats.csv") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_csv_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("CSV")
                        }
                        OutlinedButton(
                            onClick = { jsonLauncher.launch("noticap_lite_stats.json") },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("export_json_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("JSON")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatMiniPill(
    label: String,
    count: Int,
    dotColor: Color,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = contentColor,
            )
            Spacer(modifier = Modifier.weight(1f))
            Text(
                text = "$count",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
            )
        }
    }
}

@Composable
private fun SevenDayBarChartCard(
    days: List<DailyStat>,
    selectedIndex: Int,
    onSelectDay: (Int) -> Unit,
    allowedColor: Color,
    heldColor: Color,
) {
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f)
    val highlightColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)

    val rawMax = remember(days) { days.maxOfOrNull { it.total } ?: 0 }
    val chartMax = remember(rawMax) {
        when {
            rawMax <= 4 -> 4
            else -> (ceil(rawMax / 4.0) * 4).toInt()
        }
    }
    val selectedDay = days.getOrNull(selectedIndex) ?: DailyStat("Today", 0, 0)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "7-day activity",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LegendDot(color = heldColor, label = "Held")
                    LegendDot(color = allowedColor, label = "Allowed")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Selected day detail strip
            AnimatedContent(
                targetState = selectedDay,
                label = "selected_day_strip",
            ) { day ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(
                                text = day.dayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${day.total} total · ${day.quietPercent}% held quietly",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${day.held} held",
                                style = MaterialTheme.typography.labelLarge,
                                color = heldColor,
                            )
                            Text(
                                text = "${day.allowed} allowed",
                                style = MaterialTheme.typography.labelLarge,
                                color = allowedColor,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp),
            ) {
                // Y-axis reference labels
                Column(
                    modifier = Modifier
                        .width(28.dp)
                        .fillMaxHeight()
                        .padding(bottom = 26.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                    horizontalAlignment = Alignment.End,
                ) {
                    Text(
                        text = "$chartMax",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${chartMax / 2}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "0",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                        ) {
                            val chartHeight = size.height
                            val chartWidth = size.width
                            val slotCount = days.size.coerceAtLeast(1)
                            val slotWidth = chartWidth / slotCount
                            val barWidth = (slotWidth * 0.56f).coerceIn(14f, 44f)
                            val corner = CornerRadius(barWidth * 0.28f, barWidth * 0.28f)

                            // Horizontal subtle gridlines
                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = chartHeight * frac
                                drawLine(
                                    color = gridColor,
                                    start = Offset(0f, y),
                                    end = Offset(chartWidth, y),
                                    strokeWidth = 1.5f,
                                )
                            }

                            days.forEachIndexed { idx, day ->
                                val centerX = slotWidth * idx + slotWidth / 2f
                                val barLeft = centerX - barWidth / 2f

                                if (idx == selectedIndex) {
                                    drawRoundRect(
                                        color = highlightColor,
                                        topLeft = Offset(slotWidth * idx + 4f, 0f),
                                        size = Size((slotWidth - 8f).coerceAtLeast(0f), chartHeight),
                                        cornerRadius = CornerRadius(14f, 14f),
                                    )
                                }

                                // Empty track pill for easy reading
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(barLeft, 4f),
                                    size = Size(barWidth, (chartHeight - 4f).coerceAtLeast(0f)),
                                    cornerRadius = corner,
                                )

                                val allowedHeight = if (chartMax <= 0) 0f else (day.allowed.toFloat() / chartMax) * (chartHeight - 4f)
                                val heldHeight = if (chartMax <= 0) 0f else (day.held.toFloat() / chartMax) * (chartHeight - 4f)

                                if (allowedHeight > 0f) {
                                    drawRoundRect(
                                        color = allowedColor,
                                        topLeft = Offset(barLeft, chartHeight - allowedHeight),
                                        size = Size(barWidth, allowedHeight),
                                        cornerRadius = if (heldHeight > 0f) CornerRadius(4f, 4f) else corner,
                                    )
                                }
                                if (heldHeight > 0f) {
                                    val topY = (chartHeight - allowedHeight - heldHeight).coerceAtLeast(0f)
                                    drawRoundRect(
                                        color = heldColor,
                                        topLeft = Offset(barLeft, topY),
                                        size = Size(barWidth, heldHeight),
                                        cornerRadius = corner,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        // Day labels aligned under each bar
                        Row(modifier = Modifier.fillMaxWidth()) {
                            days.forEachIndexed { idx, day ->
                                val selected = idx == selectedIndex
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = day.dayLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Clip,
                                    )
                                }
                            }
                        }
                    }

                    // Full-height transparent tap overlay so tapping either a bar or its label selects that day
                    Row(modifier = Modifier.fillMaxSize()) {
                        days.forEachIndexed { idx, _ ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onSelectDay(idx) }
                                    .testTag("chart_day_$idx"),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap any day to see exact Held & Allowed numbers",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun DualProportionBar(
    allowed: Int,
    held: Int,
    allowedColor: Color,
    heldColor: Color,
    trackColor: Color,
    heightDp: Int = 8,
) {
    val total = allowed + held
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp.dp)
            .clip(CircleShape)
            .background(trackColor),
    ) {
        if (total > 0) {
            if (held > 0) {
                Box(
                    modifier = Modifier
                        .weight(held.toFloat())
                        .fillMaxHeight()
                        .background(heldColor),
                )
            }
            if (allowed > 0) {
                Box(
                    modifier = Modifier
                        .weight(allowed.toFloat())
                        .fillMaxHeight()
                        .background(allowedColor),
                )
            }
        }
    }
}

@Composable
private fun AppStatRowCard(
    stat: AppAlertStat,
    app: ManagedApp?,
    allowedColor: Color,
    heldColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 72.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppIconBadge(
                iconKey = app?.iconKey ?: "app",
                color = app?.color ?: MaterialTheme.colorScheme.primary,
                size = 42.dp,
                packageName = stat.packageName,
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stat.appName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${stat.quietPercent}% quiet",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                DualProportionBar(
                    allowed = stat.allowed,
                    held = stat.held,
                    allowedColor = allowedColor,
                    heldColor = heldColor,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    heightDp = 7,
                )
                Spacer(modifier = Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "${stat.held} held",
                        style = MaterialTheme.typography.labelSmall,
                        color = heldColor,
                    )
                    Text(
                        text = "${stat.allowed} allowed",
                        style = MaterialTheme.typography.labelSmall,
                        color = allowedColor,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Open ${stat.appName}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
