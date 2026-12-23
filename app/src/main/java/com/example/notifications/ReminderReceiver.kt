package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationManagerCompat
import com.example.data.AlertModes
import com.example.data.DateKeys
import com.example.data.DayMateDatabase
import com.example.data.DayMateRepository
import com.example.data.PreferenceKeys
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = DayMateRepository(DayMateDatabase.getInstance(appContext).dayMateDao())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent.action == NotificationChannels.ACTION_MARK_DONE) {
                    val activityId = intent.getLongExtra(NotificationChannels.EXTRA_ACTIVITY_ID, 0L)
                    val notificationId = intent.getIntExtra(NotificationChannels.EXTRA_NOTIFICATION_ID, 0)
                    if (activityId > 0L) {
                        val todayKey = DateKeys.today()
                        repository.saveRecordNote(activityId, todayKey, com.example.data.TrackerStatuses.DONE, "")
                    }
                    if (notificationId != 0) {
                        NotificationManagerCompat.from(appContext).cancel(notificationId)
                    }
                    return@launch
                }

                val scheduleId = intent.getLongExtra(NotificationChannels.EXTRA_SCHEDULE_ID, 0L)
                if (scheduleId <= 0L) return@launch

                val schedule = repository.getScheduleById(scheduleId) ?: return@launch
                if (!schedule.isEnabled) return@launch

                val activity = repository.getActivityById(schedule.activityId)
                val title = activity?.title ?: "DayMate check-in"
                val body = schedule.label.ifBlank {
                    if (schedule.alertMode == AlertModes.ALARM) {
                        "Your scheduled alarm is ringing. Take a moment for your routine."
                    } else {
                        "A gentle reminder for your routine, on your own time."
                    }
                }

                val notifId = schedule.id.toInt().coerceAtLeast(1)
                if (schedule.alertMode == AlertModes.ALARM) {
                    val vibrate = repository.getPreferenceValue(PreferenceKeys.ALARM_VIBRATION)
                        ?.toBooleanStrictOrNull() ?: true
                    NotificationChannels.showSoundAlarm(
                        context = appContext,
                        notificationId = notifId,
                        activityId = schedule.activityId,
                        title = title,
                        body = body,
                        vibrate = vibrate
                    )
                } else {
                    NotificationChannels.showSilentReminder(
                        context = appContext,
                        notificationId = notifId,
                        activityId = schedule.activityId,
                        title = title,
                        body = body
                    )
                }

                // Disable one-time schedule after firing, or reschedule repeating schedule
                if (schedule.daysMask == 0) {
                    repository.setScheduleEnabled(schedule.id, false)
                } else {
                    ReminderScheduler.schedule(appContext, schedule)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
