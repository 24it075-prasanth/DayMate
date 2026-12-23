package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.DayMateDatabase
import com.example.data.DayMateRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val repository = DayMateRepository(DayMateDatabase.getInstance(appContext).dayMateDao())

        CoroutineScope(Dispatchers.IO).launch {
            try {
                NotificationChannels.ensureChannels(appContext)
                val enabled = repository.getEnabledSchedulesOnce()
                ReminderScheduler.rescheduleAll(appContext, enabled)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
