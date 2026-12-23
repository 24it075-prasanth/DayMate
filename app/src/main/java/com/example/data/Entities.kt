package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object AlertModes {
    const val SILENT = "SILENT"
    const val ALARM = "ALARM"
}

object TrackerStatuses {
    const val DONE = "DONE"
    const val SKIPPED = "SKIPPED"
}

object PreferenceKeys {
    const val USER_NAME = "user_name"
    const val THEME_MODE = "theme_mode" // SYSTEM, LIGHT, DARK
    const val DEFAULT_ALERT_MODE = "default_alert_mode" // SILENT, ALARM
    const val ALARM_VIBRATION = "alarm_vibration" // true, false
    const val USE_24_HOUR = "use_24_hour" // true, false
    const val LAST_BACKUP_AT = "last_backup_at" // epoch millis string
    const val SHOW_COMPLETED_BOTTOM = "show_completed_bottom" // true, false
}

/**
 * Day-of-week bitmask helper: Mon=1, Tue=2, Wed=4, Thu=8, Fri=16, Sat=32, Sun=64.
 * A mask of 0 represents a one-time schedule.
 */
object DaysMask {
    const val MON = 1 shl 0
    const val TUE = 1 shl 1
    const val WED = 1 shl 2
    const val THU = 1 shl 3
    const val FRI = 1 shl 4
    const val SAT = 1 shl 5
    const val SUN = 1 shl 6
    const val ALL_DAYS = MON or TUE or WED or THU or FRI or SAT or SUN
    const val WEEKDAYS = MON or TUE or WED or THU or FRI
    const val WEEKENDS = SAT or SUN

    val ordered = listOf(
        MON to "M",
        TUE to "T",
        WED to "W",
        THU to "T",
        FRI to "F",
        SAT to "S",
        SUN to "S"
    )

    val orderedFull = listOf(
        MON to "Mon",
        TUE to "Tue",
        WED to "Wed",
        THU to "Thu",
        FRI to "Fri",
        SAT to "Sat",
        SUN to "Sun"
    )

    fun isSelected(mask: Int, dayBit: Int): Boolean = (mask and dayBit) != 0

    fun toggle(mask: Int, dayBit: Int): Int = mask xor dayBit

    /** Converts java.util.Calendar.DAY_OF_WEEK (SUNDAY=1..SATURDAY=7) to our bitmask. */
    fun fromCalendarDay(calendarDay: Int): Int = when (calendarDay) {
        java.util.Calendar.MONDAY -> MON
        java.util.Calendar.TUESDAY -> TUE
        java.util.Calendar.WEDNESDAY -> WED
        java.util.Calendar.THURSDAY -> THU
        java.util.Calendar.FRIDAY -> FRI
        java.util.Calendar.SATURDAY -> SAT
        java.util.Calendar.SUNDAY -> SUN
        else -> MON
    }

    fun formatSummary(mask: Int): String = when (mask) {
        0 -> "One-time"
        ALL_DAYS -> "Every day"
        WEEKDAYS -> "Weekdays"
        WEEKENDS -> "Weekends"
        else -> orderedFull.filter { isSelected(mask, it.first) }.joinToString(", ") { it.second }
    }
}

@Entity(tableName = "activities")
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "Personal",
    val notes: String = "",
    val colorKey: String = "teal",
    val iconKey: String = "check",
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("activityId")]
)
data class ScheduleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val hour: Int,
    val minute: Int,
    val daysMask: Int = DaysMask.ALL_DAYS,
    val alertMode: String = AlertModes.SILENT,
    val label: String = "",
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tracker_records",
    foreignKeys = [
        ForeignKey(
            entity = ActivityEntity::class,
            parentColumns = ["id"],
            childColumns = ["activityId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["activityId", "dateKey"], unique = true),
        Index("dateKey")
    ]
)
data class TrackerRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val activityId: Long,
    val dateKey: String, // yyyy-MM-dd
    val status: String = TrackerStatuses.DONE,
    val note: String = "",
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "preferences")
data class PreferenceEntity(
    @PrimaryKey val key: String,
    val value: String
)

data class UserPreferences(
    val userName: String = "",
    val themeMode: String = "SYSTEM",
    val defaultAlertMode: String = AlertModes.SILENT,
    val alarmVibration: Boolean = true,
    val use24Hour: Boolean = false,
    val lastBackupAt: Long = 0L,
    val showCompletedBottom: Boolean = true
)

data class DatabaseCounts(
    val activities: Int = 0,
    val schedules: Int = 0,
    val records: Int = 0
)

data class BackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val activities: List<ActivityEntity> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val records: List<TrackerRecordEntity> = emptyList(),
    val preferences: List<PreferenceEntity> = emptyList()
)
