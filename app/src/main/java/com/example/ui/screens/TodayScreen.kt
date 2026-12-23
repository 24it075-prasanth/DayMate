package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ActivityEntity
import com.example.data.DateKeys
import com.example.data.ScheduleEntity
import com.example.data.TrackerRecordEntity
import com.example.data.TrackerStatuses
import com.example.ui.DayMateUiState
import com.example.ui.TodayFilter
import com.example.ui.components.AlertModeBadge
import com.example.ui.components.ProgressRing
import com.example.ui.components.resolveActivityColor
import com.example.ui.components.resolveActivityIcon
import java.util.Calendar

private data class StarterIdea(
    val title: String,
    val category: String,
    val iconKey: String,
    val colorKey: String
)

private val OptionalStarterIdeas = listOf(
    StarterIdea("Morning walk", "Wellness", "run", "sage"),
    StarterIdea("Drink water", "Wellness", "water", "ocean"),
    StarterIdea("Read 10 pages", "Learning", "book", "indigo"),
    StarterIdea("Evening journal", "Evening", "journal", "amber"),
    StarterIdea("Quiet stretch", "Wellness", "calm", "teal")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TodayScreen(
    uiState: DayMateUiState,
    contentPadding: PaddingValues,
    onSelectDate: (String) -> Unit,
    onSelectFilter: (TodayFilter) -> Unit,
    onToggleDone: (Long) -> Unit,
    onToggleSkipped: (Long) -> Unit,
    onSaveNote: (activityId: Long, status: String, note: String) -> Unit,
    onAddActivity: () -> Unit,
    onAddStarterIdea: (title: String, category: String, iconKey: String, colorKey: String) -> Unit,
    onEditActivity: (ActivityEntity) -> Unit,
    onAddScheduleForActivity: (Long) -> Unit,
    onDeleteActivity: (ActivityEntity) -> Unit
) {
    val todayKey = remember { DateKeys.today() }
    val dayStripKeys = remember(todayKey) { (-4..2).map { DateKeys.shiftDays(todayKey, it) } }

    val recordsForSelectedDate = remember(uiState.records, uiState.selectedDateKey) {
        uiState.records
            .filter { it.dateKey == uiState.selectedDateKey }
            .associateBy { it.activityId }
    }

    val schedulesByActivity = remember(uiState.schedules) {
        uiState.schedules.groupBy { it.activityId }
    }

    val doneCount = remember(uiState.activities, recordsForSelectedDate) {
        uiState.activities.count { recordsForSelectedDate[it.id]?.status == TrackerStatuses.DONE }
    }
    val totalCount = uiState.activities.size
    val progress = if (totalCount == 0) 0f else doneCount.toFloat() / totalCount.toFloat()

    val filteredActivities = remember(
        uiState.activities,
        recordsForSelectedDate,
        uiState.todayFilter,
        uiState.preferences.showCompletedBottom
    ) {
        val base = when (uiState.todayFilter) {
            TodayFilter.ALL -> uiState.activities
            TodayFilter.REMAINING -> uiState.activities.filter {
                recordsForSelectedDate[it.id]?.status != TrackerStatuses.DONE
            }
            TodayFilter.DONE -> uiState.activities.filter {
                recordsForSelectedDate[it.id]?.status == TrackerStatuses.DONE
            }
        }
        if (uiState.preferences.showCompletedBottom && uiState.todayFilter == TodayFilter.ALL) {
            base.sortedBy { activity ->
                when (recordsForSelectedDate[activity.id]?.status) {
                    TrackerStatuses.DONE -> 2
                    TrackerStatuses.SKIPPED -> 1
                    else -> 0
                }
            }
        } else {
            base
        }
    }

    var noteTarget by remember { mutableStateOf<Pair<ActivityEntity, TrackerRecordEntity?>?>(null) }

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
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Greeting Banner
            item {
                TodayHeroCard(
                    userName = uiState.preferences.userName,
                    dateLabel = DateKeys.friendlyDateLabel(uiState.selectedDateKey),
                    monthYear = DateKeys.monthYearLabel(uiState.selectedDateKey),
                    doneCount = doneCount,
                    totalCount = totalCount,
                    progress = progress,
                    streak = uiState.currentStreak
                )
            }

            // 7-day selector strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    dayStripKeys.forEach { dk ->
                        val selected = dk == uiState.selectedDateKey
                        val isToday = dk == todayKey
                        val hasDone = uiState.records.any {
                            it.dateKey == dk && it.status == TrackerStatuses.DONE
                        }
                        DayPill(
                            weekday = DateKeys.shortWeekday(dk).take(3),
                            dayNum = DateKeys.dayNumber(dk),
                            selected = selected,
                            isToday = isToday,
                            hasActivity = hasDone,
                            onClick = { onSelectDate(dk) }
                        )
                    }
                }
            }

            if (uiState.activities.isEmpty()) {
                item {
                    EmptyRoutineCard(
                        onAddActivity = onAddActivity,
                        onPickStarterIdea = onAddStarterIdea
                    )
                }
            } else {
                // Filter row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TodayFilter.entries.forEach { filter ->
                            FilterChip(
                                selected = uiState.todayFilter == filter,
                                onClick = { onSelectFilter(filter) },
                                label = { Text(filter.label) },
                                modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filteredActivities.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(32.dp)
                                )
                                Text(
                                    text = if (uiState.todayFilter == TodayFilter.REMAINING) {
                                        "Nothing left for ${DateKeys.friendlyDateLabel(uiState.selectedDateKey).lowercase()}"
                                    } else {
                                        "No completed items yet"
                                    },
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "Move at your own pace — every check-in stays saved offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                } else {
                    items(filteredActivities, key = { it.id }) { activity ->
                        val record = recordsForSelectedDate[activity.id]
                        val dayBit = DateKeys.dayBitForDate(uiState.selectedDateKey)
                        val activeSchedules = schedulesByActivity[activity.id].orEmpty()
                            .filter { it.isEnabled && (it.daysMask == 0 || (it.daysMask and dayBit) != 0) }

                        ActivityTodayCard(
                            activity = activity,
                            record = record,
                            activeSchedules = activeSchedules,
                            use24Hour = uiState.preferences.use24Hour,
                            onToggleDone = { onToggleDone(activity.id) },
                            onToggleSkip = { onToggleSkipped(activity.id) },
                            onAddNote = { noteTarget = activity to record },
                            onEdit = { onEditActivity(activity) },
                            onAddReminder = { onAddScheduleForActivity(activity.id) },
                            onDelete = { onDeleteActivity(activity) }
                        )
                    }
                }
            }
        }
    }

    noteTarget?.let { (activity, record) ->
        NoteEntryDialog(
            activityTitle = activity.title,
            initialNote = record?.note.orEmpty(),
            initialStatus = record?.status ?: TrackerStatuses.DONE,
            onDismiss = { noteTarget = null },
            onSave = { status, note ->
                onSaveNote(activity.id, status, note)
                noteTarget = null
            }
        )
    }
}

@Composable
private fun TodayHeroCard(
    userName: String,
    dateLabel: String,
    monthYear: String,
    doneCount: Int,
    totalCount: Int,
    progress: Float,
    streak: Int
) {
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val headingText = if (userName.isNotBlank()) "$greeting, $userName" else greeting

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(174.dp),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_daymate_hero),
                contentDescription = "Calm morning sunrise horizon",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Soft warm scrim for strong readable contrast on left
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xEC163E35),
                                Color(0xCC1C4E42),
                                Color(0x661C4E42)
                            )
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$dateLabel · $monthYear",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFDCEEE7)
                    )
                    Text(
                        text = headingText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (totalCount == 0) {
                            "Your routine. Your time. Your progress."
                        } else if (doneCount == totalCount) {
                            "All chosen routines checked in."
                        } else {
                            "$doneCount of $totalCount done · ${if (streak > 0) "$streak-day streak" else "Offline & private"}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFEAF5F0)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                ProgressRing(
                    progress = progress,
                    size = 78.dp,
                    strokeWidth = 8.dp,
                    trackColor = Color.White.copy(alpha = 0.22f),
                    progressColor = Color(0xFFF6B980)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = if (totalCount == 0) "—" else "$doneCount/$totalCount",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "done",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFDCEEE7)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayPill(
    weekday: String,
    dayNum: String,
    selected: Boolean,
    isToday: Boolean,
    hasActivity: Boolean,
    onClick: () -> Unit
) {
    val bgColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            isToday -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = spring(),
        label = "day_pill_bg"
    )
    val contentColor = when {
        selected -> MaterialTheme.colorScheme.onPrimary
        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        tonalElevation = if (selected) 2.dp else 0.dp,
        modifier = Modifier
            .width(54.dp)
            .height(68.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = weekday,
                style = MaterialTheme.typography.labelSmall,
                color = contentColor.copy(alpha = 0.8f)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = dayNum,
                style = MaterialTheme.typography.titleMedium,
                color = contentColor,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (hasActivity) {
                            if (selected) Color(0xFFF6B980) else MaterialTheme.colorScheme.primary
                        } else Color.Transparent
                    )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyRoutineCard(
    onAddActivity: () -> Unit,
    onPickStarterIdea: (String, String, String, String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_empty_routine),
                contentDescription = "Open journal and teacup illustration",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .clip(RoundedCornerShape(16.dp))
            )
            Text(
                text = "Start with what matters to you",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "DayMate has zero forced tasks or preset alarm times. Add only the activities you choose, at your own pace.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Button(
                onClick = onAddActivity,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("empty_add_activity_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add your first activity")
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Optional ideas (tap to customize):",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    OptionalStarterIdeas.forEach { idea ->
                        SuggestionChip(
                            onClick = {
                                onPickStarterIdea(idea.title, idea.category, idea.iconKey, idea.colorKey)
                            },
                            label = { Text(idea.title) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActivityTodayCard(
    activity: ActivityEntity,
    record: TrackerRecordEntity?,
    activeSchedules: List<ScheduleEntity>,
    use24Hour: Boolean,
    onToggleDone: () -> Unit,
    onToggleSkip: () -> Unit,
    onAddNote: () -> Unit,
    onEdit: () -> Unit,
    onAddReminder: () -> Unit,
    onDelete: () -> Unit
) {
    val isDone = record?.status == TrackerStatuses.DONE
    val isSkipped = record?.status == TrackerStatuses.SKIPPED
    val accent = resolveActivityColor(activity.colorKey)
    val icon = resolveActivityIcon(activity.iconKey)
    var menuExpanded by remember { mutableStateOf(false) }

    val cardBg by animateColorAsState(
        targetValue = when {
            isDone -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
            isSkipped -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        label = "activity_card_bg"
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("activity_card_${activity.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isDone) 0.dp else 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleDone)
                .padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = if (isDone) 0.14f else 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = activity.category,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = activity.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isDone || isSkipped) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = when {
                            isDone -> "Done"
                            isSkipped -> "Skipped"
                            else -> activity.category
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    activeSchedules.firstOrNull()?.let { sched ->
                        AlertModeBadge(
                            alertMode = sched.alertMode,
                            timeText = DateKeys.formatTime(sched.hour, sched.minute, use24Hour)
                        )
                    }
                    if (activeSchedules.size > 1) {
                        Text(
                            text = "+${activeSchedules.size - 1}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                val displayNote = record?.note?.takeIf { it.isNotBlank() } ?: activity.notes.takeIf { it.isNotBlank() }
                if (displayNote != null) {
                    Text(
                        text = displayNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onToggleDone,
                modifier = Modifier.testTag("toggle_done_${activity.id}")
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                    contentDescription = if (isDone) "Mark not done" else "Mark done",
                    tint = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    modifier = Modifier.size(28.dp)
                )
            }

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "More options",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(if (isSkipped) "Clear skipped" else "Skip today") },
                        leadingIcon = { Icon(Icons.Outlined.SkipNext, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onToggleSkip()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Add check-in note") },
                        leadingIcon = { Icon(Icons.Outlined.EditNote, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddNote()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Set reminder or alarm") },
                        leadingIcon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        onClick = {
                            menuExpanded = false
                            onAddReminder()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Edit activity") },
                        onClick = {
                            menuExpanded = false
                            onEdit()
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            menuExpanded = false
                            onDelete()
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun NoteEntryDialog(
    activityTitle: String,
    initialNote: String,
    initialStatus: String,
    onDismiss: () -> Unit,
    onSave: (status: String, note: String) -> Unit
) {
    var note by remember { mutableStateOf(initialNote) }
    var status by remember { mutableStateOf(initialStatus) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Check-in note · $activityTitle") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status == TrackerStatuses.DONE,
                        onClick = { status = TrackerStatuses.DONE },
                        label = { Text("Done") }
                    )
                    FilterChip(
                        selected = status == TrackerStatuses.SKIPPED,
                        onClick = { status = TrackerStatuses.SKIPPED },
                        label = { Text("Skipped") }
                    )
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Reflection or detail") },
                    placeholder = { Text("How did it go?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(status, note) }) {
                Text("Save note")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
