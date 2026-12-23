package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R

object NotificationChannels {
    const val SILENT_CHANNEL_ID = "daymate_silent_reminders"
    const val ALARM_CHANNEL_ID = "daymate_sound_alarms"
    const val ACTION_MARK_DONE = "com.example.daymate.ACTION_MARK_DONE"
    const val EXTRA_ACTIVITY_ID = "extra_activity_id"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    const val EXTRA_ALERT_MODE = "extra_alert_mode"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return

        val silentChannel = NotificationChannel(
            SILENT_CHANNEL_ID,
            context.getString(R.string.channel_silent_name),
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = context.getString(R.string.channel_silent_desc)
            setSound(null, null)
            enableVibration(false)
            setShowBadge(true)
        }

        val alarmSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val alarmChannel = NotificationChannel(
            ALARM_CHANNEL_ID,
            context.getString(R.string.channel_alarm_name),
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = context.getString(R.string.channel_alarm_desc)
            setSound(alarmSoundUri, audioAttributes)
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 450, 250, 450)
            setShowBadge(true)
        }

        manager.createNotificationChannel(silentChannel)
        manager.createNotificationChannel(alarmChannel)
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showSilentReminder(
        context: Context,
        notificationId: Int,
        activityId: Long,
        title: String,
        body: String
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, SILENT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_silent)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Silent reminder")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .apply {
                if (activityId > 0L) {
                    val doneIntent = PendingIntent.getBroadcast(
                        context,
                        notificationId + 100000,
                        Intent(context, ReminderReceiver::class.java).apply {
                            action = ACTION_MARK_DONE
                            putExtra(EXTRA_ACTIVITY_ID, activityId)
                            putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    addAction(0, "Mark done", doneIntent)
                }
            }
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        }
    }

    fun showSoundAlarm(
        context: Context,
        notificationId: Int,
        activityId: Long,
        title: String,
        body: String,
        vibrate: Boolean
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val openIntent = PendingIntent.getActivity(
            context,
            notificationId,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        val builder = NotificationCompat.Builder(context, ALARM_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_alarm)
            .setContentTitle(title)
            .setContentText(body)
            .setSubText("Sound alarm")
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSound(alarmUri)
            .setAutoCancel(true)
            .setContentIntent(openIntent)

        if (vibrate) {
            builder.setVibrate(longArrayOf(0, 450, 250, 450))
        } else {
            builder.setVibrate(null)
        }

        if (activityId > 0L) {
            val doneIntent = PendingIntent.getBroadcast(
                context,
                notificationId + 100000,
                Intent(context, ReminderReceiver::class.java).apply {
                    action = ACTION_MARK_DONE
                    putExtra(EXTRA_ACTIVITY_ID, activityId)
                    putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, "Mark done", doneIntent)
        }

        runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, builder.build())
        }
    }
}
