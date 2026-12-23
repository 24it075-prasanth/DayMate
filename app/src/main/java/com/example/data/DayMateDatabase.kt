package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ActivityEntity::class,
        ScheduleEntity::class,
        TrackerRecordEntity::class,
        PreferenceEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class DayMateDatabase : RoomDatabase() {
    abstract fun dayMateDao(): DayMateDao

    companion object {
        private const val DATABASE_NAME = "daymate_local.db"

        @Volatile
        private var INSTANCE: DayMateDatabase? = null

        fun getInstance(context: Context): DayMateDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    DayMateDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
