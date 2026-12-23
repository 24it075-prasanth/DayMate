package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.AlertModes
import com.example.data.DaysMask
import com.example.data.ScheduleEntity
import java.util.Calendar

object ReminderScheduler {

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun computeNextTriggerMillis(
        hour: Int,
        minute: Int,
        daysMask: Int,
        nowMillis: Long = System.currentTimeMillis()
    ): Long? {
        val candidate = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        if (daysMask == 0) {
            if (candidate.timeInMillis <= nowMillis) {
                candidate.add(Calendar.DAY_OF_YEAR, 1)
            }
            return candidate.timeInMillis
        }

        for (dayOffset in 0..7) {
            val check = (candidate.clone() as Calendar).apply {
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            val bit = DaysMask.fromCalendarDay(check.get(Calendar.DAY_OF_WEEK))
            if (DaysMask.isSelected(daysMask, bit) && check.timeInMillis > nowMillis) {
                return check.timeInMillis
            }
        }
        return null
    }

    fun schedule(context: Context, schedule: ScheduleEntity) {
        if (!schedule.isEnabled) {
            cancel(context, schedule.id)
            return
        }
        val triggerAt = computeNextTriggerMillis(schedule.hour, schedule.minute, schedule.daysMask)
            ?: return
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val pendingIntent = buildPendingIntent(context, schedule.id, schedule.alertMode)

        runCatching {
            if (schedule.alertMode == AlertModes.ALARM && canScheduleExactAlarms(context)) {
                val showIntent = PendingIntent.getActivity(
                    context,
                    (schedule.id.toInt() + 50000),
                    Intent(context, com.example.MainActivity::class.java),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAt, showIntent),
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        }
    }

    fun cancel(context: Context, scheduleId: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAll(context: Context, schedules: List<ScheduleEntity>) {
        schedules.forEach { schedule ->
            if (schedule.isEnabled) {
                schedule(context, schedule)
            } else {
                cancel(context, schedule.id)
            }
        }
    }

    private fun buildPendingIntent(
        context: Context,
        scheduleId: Long,
        alertMode: String
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(NotificationChannels.EXTRA_SCHEDULE_ID, scheduleId)
            putExtra(NotificationChannels.EXTRA_ALERT_MODE, alertMode)
        }
        return PendingIntent.getBroadcast(
            context,
            scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
