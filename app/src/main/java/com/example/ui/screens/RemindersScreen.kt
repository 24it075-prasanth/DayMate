package com.example.ui.screens

import android.content.Intent
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ActivityEntity
import com.example.data.AlertModes
import com.example.data.DateKeys
import com.example.data.ScheduleEntity
import com.example.notifications.ReminderScheduler
import com.example.ui.DayMateUiState
import com.example.ui.components.SectionHeader
import com.example.ui.components.WeekdayDotsRow

@Composable
fun RemindersScreen(
    uiState: DayMateUiState,
    hasNotificationPermission: Boolean,
    contentPadding: PaddingValues,
    onRequestNotificationPermission: () -> Unit,
    onAddScheduleWithMode: (String) -> Unit,
    onEditSchedule: (ScheduleEntity) -> Unit,
    onToggleSchedule: (ScheduleEntity, Boolean) -> Unit,
    onDeleteSchedule: (ScheduleEntity) -> Unit,
    onTestSilent: () -> Unit,
    onTestAlarm: () -> Unit,
    onAddActivityFirst: () -> Unit
) {
    val context = LocalContext.current
    val activityMap = remember(uiState.activities) { uiState.activities.associateBy { it.id } }

    val soundAlarms = remember(uiState.schedules) {
        uiState.schedules.filter { it.alertMode == AlertModes.ALARM }
    }
    val silentReminders = remember(uiState.schedules) {
        uiState.schedules.filter { it.alertMode == AlertModes.SILENT }
    }
    val canExact = remember(uiState.schedules) { ReminderScheduler.canScheduleExactAlarms(context) }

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
                        text = "Reminders & Alarms",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Silent reminders and sound alarms use separate Android channels and only fire at times you pick.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!hasNotificationPermission) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = "Notifications needed",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Notifications are off",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Enable permission so your chosen alerts can appear offline.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                            Button(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.testTag("grant_notifications_button")
                            ) {
                                Text("Allow")
                            }
                        }
                    }
                }
            }

            if (uiState.activities.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest)
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Create an activity first",
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = "Once you add an activity, you can attach any number of silent reminders or sound alarms to it.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onAddActivityFirst,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add an activity")
                            }
                        }
                    }
                }
            } else {
                // Separate quick-create buttons
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onAddScheduleWithMode(AlertModes.SILENT) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_silent_reminder_button")
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Silent", maxLines = 1)
                        }
                        Button(
                            onClick = { onAddScheduleWithMode(AlertModes.ALARM) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("add_sound_alarm_button")
                        ) {
                            Icon(
                                Icons.Outlined.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("New Alarm", maxLines = 1)
                        }
                    }
                }

                // SECTION 1: SOUND ALARMS
                item {
                    SectionHeader(
                        title = "Sound Alarms (${soundAlarms.size})",
                        subtitle = "Audible alarm channel · uses your exact selected time",
                        trailing = {
                            TextButton(
                                onClick = onTestAlarm,
                                modifier = Modifier.testTag("test_alarm_button")
                            ) {
                                Icon(
                                    Icons.Outlined.VolumeUp,
                                    contentDescription = "Test sound alarm",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test")
                            }
                        }
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canExact && soundAlarms.isNotEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Grant Alarms & Reminders access for exact-minute alarm timing.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                                    }
                                }) {
                                    Text("Open")
                                }
                            }
                        }
                    }
                }

                if (soundAlarms.isEmpty()) {
                    item {
                        EmptyScheduleSectionCard(
                            text = "No sound alarms set. Add one only when you want an audible alert."
                        )
                    }
                } else {
                    items(soundAlarms, key = { "alarm_${it.id}" }) { schedule ->
                        ScheduleItemCard(
                            schedule = schedule,
                            activity = activityMap[schedule.activityId],
                            use24Hour = uiState.preferences.use24Hour,
                            accentColor = MaterialTheme.colorScheme.tertiary,
                            accentContainer = MaterialTheme.colorScheme.tertiaryContainer,
                            onEdit = { onEditSchedule(schedule) },
                            onToggle = { onToggleSchedule(schedule, it) },
                            onDelete = { onDeleteSchedule(schedule) }
                        )
                    }
                }

                item { Spacer(modifier = Modifier.height(6.dp)) }

                // SECTION 2: SILENT REMINDERS
                item {
                    SectionHeader(
                        title = "Silent Reminders (${silentReminders.size})",
                        subtitle = "Zero sound, zero vibration · gentle status check-in",
                        trailing = {
                            TextButton(
                                onClick = onTestSilent,
                                modifier = Modifier.testTag("test_silent_button")
                            ) {
                                Icon(
                                    Icons.Outlined.NotificationsOff,
                                    contentDescription = "Test silent reminder",
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Test")
                            }
                        }
                    )
                }

                if (silentReminders.isEmpty()) {
                    item {
                        EmptyScheduleSectionCard(
                            text = "No silent reminders yet. Great for gentle, sound-free nudges."
                        )
                    }
                } else {
                    items(silentReminders, key = { "silent_${it.id}" }) { schedule ->
                        ScheduleItemCard(
                            schedule = schedule,
                            activity = activityMap[schedule.activityId],
                            use24Hour = uiState.preferences.use24Hour,
                            accentColor = MaterialTheme.colorScheme.secondary,
                            accentContainer = MaterialTheme.colorScheme.secondaryContainer,
                            onEdit = { onEditSchedule(schedule) },
                            onToggle = { onToggleSchedule(schedule, it) },
                            onDelete = { onDeleteSchedule(schedule) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyScheduleSectionCard(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
    }
}

@Composable
private fun ScheduleItemCard(
    schedule: ScheduleEntity,
    activity: ActivityEntity?,
    use24Hour: Boolean,
    accentColor: Color,
    accentContainer: Color,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val isAlarm = schedule.alertMode == AlertModes.ALARM
    val alpha = if (schedule.isEnabled) 1f else 0.58f

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("schedule_card_${schedule.id}"),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        elevation = CardDefaults.cardElevation(defaultElevation = if (schedule.isEnabled) 1.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onEdit)
                .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(accentContainer.copy(alpha = alpha)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isAlarm) Icons.Outlined.Alarm else Icons.Outlined.NotificationsOff,
                    contentDescription = if (isAlarm) "Sound alarm" else "Silent reminder",
                    tint = accentColor.copy(alpha = alpha),
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = DateKeys.formatTime(schedule.hour, schedule.minute, use24Hour),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = activity?.title ?: "Routine",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = alpha),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (schedule.label.isNotBlank()) {
                    Text(
                        text = schedule.label,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                WeekdayDotsRow(daysMask = schedule.daysMask, activeColor = accentColor)
            }
            Switch(
                checked = schedule.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(checkedTrackColor = accentColor),
                modifier = Modifier.testTag("toggle_schedule_${schedule.id}")
            )
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_schedule_${schedule.id}")
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = "Delete reminder",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
