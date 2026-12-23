package com.example

import android.app.Application
import com.example.data.DayMateDatabase
import com.example.data.DayMateRepository
import com.example.notifications.NotificationChannels

class DayMateApplication : Application() {
    val database: DayMateDatabase by lazy { DayMateDatabase.getInstance(this) }
    val repository: DayMateRepository by lazy { DayMateRepository(database.dayMateDao()) }

    override fun onCreate() {
        super.onCreate()
        NotificationChannels.ensureChannels(this)
    }
}
