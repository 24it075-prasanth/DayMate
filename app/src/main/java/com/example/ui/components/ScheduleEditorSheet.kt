package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ActivityEntity
import com.example.data.AlertModes
import com.example.data.DaysMask
import com.example.data.ScheduleEntity
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleEditorSheet(
    activities: List<ActivityEntity>,
    initialSchedule: ScheduleEntity?,
    preselectedActivityId: Long? = null,
    defaultAlertMode: String = AlertModes.SILENT,
    use24Hour: Boolean = false,
    onDismiss: () -> Unit,
    onSave: (
        id: Long,
        activityId: Long,
        hour: Int,
        minute: Int,
        daysMask: Int,
        alertMode: String,
        label: String,
        isEnabled: Boolean
    ) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val now = remember { Calendar.getInstance() }

    var selectedActivityId by remember(initialSchedule, preselectedActivityId, activities) {
        mutableStateOf(
            initialSchedule?.activityId
                ?: preselectedActivityId
                ?: activities.firstOrNull()?.id
                ?: 0L
        )
    }
    var alertMode by remember(initialSchedule, defaultAlertMode) {
        mutableStateOf(initialSchedule?.alertMode ?: defaultAlertMode)
    }
    var daysMask by remember(initialSchedule) {
        mutableIntStateOf(initialSchedule?.daysMask ?: DaysMask.ALL_DAYS)
    }
    var label by remember(initialSchedule) {
        mutableStateOf(initialSchedule?.label.orEmpty())
    }
    var isEnabled by remember(initialSchedule) {
        mutableStateOf(initialSchedule?.isEnabled ?: true)
    }

    val timePickerState = rememberTimePickerState(
        initialHour = initialSchedule?.hour ?: now.get(Calendar.HOUR_OF_DAY),
        initialMinute = initialSchedule?.minute ?: ((now.get(Calendar.MINUTE) / 5) * 5 + 5) % 60,
        is24Hour = use24Hour
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (initialSchedule == null) "Set Your Time" else "Edit Schedule",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (onDelete != null) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_schedule_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Delete schedule",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Explicit choice between Silent Reminder and Sound Alarm
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Alert type", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AlertModeChoiceCard(
                        title = "Silent Reminder",
                        subtitle = "No sound, gentle check-in",
                        icon = Icons.Outlined.NotificationsOff,
                        selected = alertMode == AlertModes.SILENT,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        onClick = { alertMode = AlertModes.SILENT },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_silent_option")
                    )
                    AlertModeChoiceCard(
                        title = "Sound Alarm",
                        subtitle = "Audible alert channel",
                        icon = Icons.Outlined.Alarm,
                        selected = alertMode == AlertModes.ALARM,
                        accentColor = MaterialTheme.colorScheme.tertiary,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        onClick = { alertMode = AlertModes.ALARM },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_alarm_option")
                    )
                }
            }

            // Linked activity selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Activity", style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activities.forEach { activity ->
                        FilterChip(
                            selected = activity.id == selectedActivityId,
                            onClick = { selectedActivityId = activity.id },
                            label = { Text(activity.title, maxLines = 1) }
                        )
                    }
                }
            }

            // User-selected time picker
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Choose your exact time",
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.align(Alignment.Start)
                )
                TimePicker(state = timePickerState)
            }

            // Repeat days selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Repeat",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = DaysMask.formatSummary(daysMask),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    DaysMask.ordered.forEach { (bit, letter) ->
                        val selected = DaysMask.isSelected(daysMask, bit)
                        val activeColor = if (alertMode == AlertModes.ALARM) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.secondary
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable { daysMask = DaysMask.toggle(daysMask, bit) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (selected) activeColor
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = daysMask == DaysMask.ALL_DAYS,
                        onClick = { daysMask = DaysMask.ALL_DAYS },
                        label = { Text("Every day") }
                    )
                    FilterChip(
                        selected = daysMask == DaysMask.WEEKDAYS,
                        onClick = { daysMask = DaysMask.WEEKDAYS },
                        label = { Text("Weekdays") }
                    )
                    FilterChip(
                        selected = daysMask == 0,
                        onClick = { daysMask = 0 },
                        label = { Text("One-time") }
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Message (optional)") },
                placeholder = { Text("What should DayMate say?") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("schedule_label_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enabled", style = MaterialTheme.typography.titleSmall)
                    Text(
                        text = if (isEnabled) "Will trigger at your chosen time" else "Paused until turned on",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = isEnabled,
                    onCheckedChange = { isEnabled = it }
                )
            }

            Button(
                onClick = {
                    onSave(
                        initialSchedule?.id ?: 0L,
                        selectedActivityId,
                        timePickerState.hour,
                        timePickerState.minute,
                        daysMask,
                        alertMode,
                        label,
                        isEnabled
                    )
                },
                enabled = selectedActivityId > 0L,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_schedule_button")
            ) {
                Text(
                    if (alertMode == AlertModes.ALARM) "Save sound alarm"
                    else "Save silent reminder"
                )
            }
        }
    }
}

@Composable
private fun AlertModeChoiceCard(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: androidx.compose.ui.graphics.Color,
    containerColor: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        modifier = modifier.border(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(16.dp)
        ),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) containerColor.copy(alpha = 0.65f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (selected) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
