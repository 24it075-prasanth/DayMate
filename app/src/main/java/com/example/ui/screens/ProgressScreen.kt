package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material.icons.outlined.WorkspacePremium
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.DateKeys
import com.example.data.TrackerStatuses
import com.example.ui.DailyBarStat
import com.example.ui.DayMateUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.resolveActivityColor
import com.example.ui.components.resolveActivityIcon

@Composable
fun ProgressScreen(
    uiState: DayMateUiState,
    contentPadding: PaddingValues,
    onSelectProgressDate: (String) -> Unit,
    onDeleteRecord: (Long) -> Unit
) {
    val todayKey = remember { DateKeys.today() }
    val activityMap = remember(uiState.activities) { uiState.activities.associateBy { it.id } }

    // Build last 28 days (4 weeks) heatmap ending today
    val heatmapDays = remember(todayKey) {
        (-27..0).map { DateKeys.shiftDays(todayKey, it) }
    }
    val doneCountByDate = remember(uiState.records) {
        uiState.records
            .filter { it.status == TrackerStatuses.DONE }
            .groupingBy { it.dateKey }
            .eachCount()
    }
    val recordsForSelectedDay = remember(uiState.records, uiState.selectedProgressDateKey) {
        uiState.records.filter { it.dateKey == uiState.selectedProgressDateKey }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Your Progress",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Measured gently from your local SQLite check-in history.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Summary KPI Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatKpiCard(
                        label = "Current streak",
                        value = "${uiState.currentStreak}d",
                        icon = Icons.Outlined.LocalFireDepartment,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = "Best streak",
                        value = "${uiState.bestStreak}d",
                        icon = Icons.Outlined.WorkspacePremium,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatKpiCard(
                        label = "Check-ins",
                        value = "${uiState.totalDoneAllTime}",
                        icon = Icons.Outlined.Timeline,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-day completion bar chart
            item {
                WeeklyChartCard(bars = uiState.weeklyBars)
            }

            // 28-day consistency heatmap
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeader(
                            title = "Last 28 days",
                            subtitle = "Tap any day to inspect check-ins"
                        )
                        val maxPerDay = uiState.activities.size.coerceAtLeast(1)
                        val rows = heatmapDays.chunked(7)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            rows.forEach { week ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    week.forEach { dk ->
                                        val count = doneCountByDate[dk] ?: 0
                                        val intensity = (count.toFloat() / maxPerDay.toFloat()).coerceIn(0f, 1f)
                                        val selected = dk == uiState.selectedProgressDateKey
                                        val bg = when {
                                            count == 0 -> MaterialTheme.colorScheme.surfaceVariant
                                            intensity < 0.4f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                            intensity < 0.8f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.58f)
                                            else -> MaterialTheme.colorScheme.primary
                                        }
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .size(40.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(bg)
                                                .clickable { onSelectProgressDate(dk) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = DateKeys.dayNumber(dk),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected || dk == todayKey) FontWeight.Bold else FontWeight.Normal,
                                                color = if (intensity >= 0.8f && count > 0) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (selected) {
                                                Box(
                                                    modifier = Modifier
                                                        .align(Alignment.BottomCenter)
                                                        .padding(bottom = 3.dp)
                                                        .size(4.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (intensity >= 0.8f && count > 0) MaterialTheme.colorScheme.onPrimary
                                                            else MaterialTheme.colorScheme.tertiary
                                                        )
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Selected day log
            item {
                SectionHeader(
                    title = "Log for ${DateKeys.friendlyDateLabel(uiState.selectedProgressDateKey)}",
                    subtitle = "${recordsForSelectedDay.size} recorded item${if (recordsForSelectedDay.size == 1) "" else "s"}"
                )
            }

            if (recordsForSelectedDay.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Text(
                            text = "No check-ins recorded on this date.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(recordsForSelectedDay, key = { "rec_${it.id}" }) { record ->
                    val activity = activityMap[record.activityId]
                    val accent = resolveActivityColor(activity?.colorKey ?: "teal")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accent.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = resolveActivityIcon(activity?.iconKey ?: "check"),
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activity?.title ?: "Activity",
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = buildString {
                                        append(if (record.status == TrackerStatuses.DONE) "Completed" else "Skipped")
                                        if (record.note.isNotBlank()) {
                                            append(" · ")
                                            append(record.note)
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onDeleteRecord(record.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Remove record",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Per-activity 14-day breakdown
            if (uiState.activityStats.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "By activity (14 days)",
                        subtitle = "Your personal consistency across each routine"
                    )
                }
                items(uiState.activityStats, key = { "stat_${it.activity.id}" }) { stat ->
                    val accent = resolveActivityColor(stat.activity.colorKey)
                    val rate = (stat.last14DaysDone / 14f).coerceIn(0f, 1f)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = stat.activity.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${stat.last14DaysDone}/14 days · ${stat.totalDone} total",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { rate },
                                color = accent,
                                trackColor = accent.copy(alpha = 0.14f),
                                strokeCap = StrokeCap.Round,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatKpiCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WeeklyChartCard(bars: List<DailyBarStat>) {
    val primary = MaterialTheme.colorScheme.primary
    val track = MaterialTheme.colorScheme.surfaceVariant
    val maxVal = remember(bars) { bars.maxOfOrNull { maxOf(it.doneCount, it.totalCount) }?.coerceAtLeast(1) ?: 1 }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            SectionHeader(
                title = "Past 7 days",
                subtitle = "Completed activities per day"
            )
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
            ) {
                val count = bars.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtMost(32.dp.toPx())
                val chartHeight = size.height

                bars.forEachIndexed { index, stat ->
                    val x = slotWidth * index + (slotWidth - barWidth) / 2f
                    // Track pill
                    drawRoundRect(
                        color = track,
                        topLeft = Offset(x, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(12f, 12f)
                    )
                    // Fill bar
                    val ratio = if (maxVal == 0) 0f else (stat.doneCount.toFloat() / maxVal.toFloat()).coerceIn(0f, 1f)
                    if (ratio > 0f) {
                        val filledHeight = (chartHeight * ratio).coerceAtLeast(10f)
                        drawRoundRect(
                            color = primary,
                            topLeft = Offset(x, chartHeight - filledHeight),
                            size = Size(barWidth, filledHeight),
                            cornerRadius = CornerRadius(12f, 12f)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                bars.forEach { stat ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "${stat.doneCount}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = stat.label.take(3),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
