package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class DayMateRepository(private val dao: DayMateDao) {

    val activeActivities: Flow<List<ActivityEntity>> = dao.observeActiveActivities()
    val allActivities: Flow<List<ActivityEntity>> = dao.observeAllActivities()
    val allSchedules: Flow<List<ScheduleEntity>> = dao.observeAllSchedules()
    val allRecords: Flow<List<TrackerRecordEntity>> = dao.observeAllRecords()

    val preferences: Flow<UserPreferences> = dao.observePreferences().map { list ->
        val map = list.associate { it.key to it.value }
        UserPreferences(
            userName = map[PreferenceKeys.USER_NAME].orEmpty(),
            themeMode = map[PreferenceKeys.THEME_MODE] ?: "SYSTEM",
            defaultAlertMode = map[PreferenceKeys.DEFAULT_ALERT_MODE] ?: AlertModes.SILENT,
            alarmVibration = map[PreferenceKeys.ALARM_VIBRATION]?.toBooleanStrictOrNull() ?: true,
            use24Hour = map[PreferenceKeys.USE_24_HOUR]?.toBooleanStrictOrNull() ?: false,
            lastBackupAt = map[PreferenceKeys.LAST_BACKUP_AT]?.toLongOrNull() ?: 0L,
            showCompletedBottom = map[PreferenceKeys.SHOW_COMPLETED_BOTTOM]?.toBooleanStrictOrNull() ?: true
        )
    }

    suspend fun saveActivity(activity: ActivityEntity): Long {
        return if (activity.id == 0L) {
            dao.insertActivity(activity)
        } else {
            dao.updateActivity(activity)
            activity.id
        }
    }

    suspend fun deleteActivityById(id: Long) = dao.deleteActivityById(id)

    suspend fun getActivityById(id: Long): ActivityEntity? = dao.getActivityById(id)

    suspend fun saveSchedule(schedule: ScheduleEntity): Long {
        return if (schedule.id == 0L) {
            dao.insertSchedule(schedule)
        } else {
            dao.updateSchedule(schedule)
            schedule.id
        }
    }

    suspend fun setScheduleEnabled(id: Long, enabled: Boolean) = dao.setScheduleEnabled(id, enabled)

    suspend fun deleteScheduleById(id: Long) = dao.deleteScheduleById(id)

    suspend fun getScheduleById(id: Long): ScheduleEntity? = dao.getScheduleById(id)

    suspend fun getEnabledSchedulesOnce(): List<ScheduleEntity> = dao.getEnabledSchedulesOnce()

    suspend fun toggleActivityDone(activityId: Long, dateKey: String) {
        val existing = dao.getRecord(activityId, dateKey)
        if (existing != null && existing.status == TrackerStatuses.DONE) {
            dao.deleteRecord(activityId, dateKey)
        } else {
            dao.upsertRecord(
                TrackerRecordEntity(
                    id = existing?.id ?: 0L,
                    activityId = activityId,
                    dateKey = dateKey,
                    status = TrackerStatuses.DONE,
                    note = existing?.note.orEmpty(),
                    completedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun markActivitySkipped(activityId: Long, dateKey: String, note: String = "") {
        val existing = dao.getRecord(activityId, dateKey)
        if (existing != null && existing.status == TrackerStatuses.SKIPPED && note.isEmpty()) {
            dao.deleteRecord(activityId, dateKey)
        } else {
            dao.upsertRecord(
                TrackerRecordEntity(
                    id = existing?.id ?: 0L,
                    activityId = activityId,
                    dateKey = dateKey,
                    status = TrackerStatuses.SKIPPED,
                    note = note.ifBlank { existing?.note.orEmpty() },
                    completedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun saveRecordNote(activityId: Long, dateKey: String, status: String, note: String) {
        val existing = dao.getRecord(activityId, dateKey)
        dao.upsertRecord(
            TrackerRecordEntity(
                id = existing?.id ?: 0L,
                activityId = activityId,
                dateKey = dateKey,
                status = status,
                note = note.trim(),
                completedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteRecordById(id: Long) = dao.deleteRecordById(id)

    suspend fun setPreference(key: String, value: String) {
        dao.setPreference(PreferenceEntity(key = key, value = value))
    }

    suspend fun getPreferenceValue(key: String): String? = dao.getPreferenceValue(key)

    suspend fun exportBackupPayload(): BackupPayload {
        return BackupPayload(
            schemaVersion = 1,
            exportedAt = System.currentTimeMillis(),
            activities = dao.getAllActivitiesOnce(),
            schedules = dao.getAllSchedulesOnce(),
            records = dao.getAllRecordsOnce(),
            preferences = dao.getAllPreferencesOnce()
        )
    }

    suspend fun restoreBackup(payload: BackupPayload, replaceExisting: Boolean) {
        if (replaceExisting) {
            dao.replaceAllWithBackup(payload)
        } else {
            dao.mergeWithBackup(payload)
        }
    }

    suspend fun clearAllUserData() = dao.clearAllUserData()
}

object DateKeys {
    private val keyFormatter: ThreadLocal<SimpleDateFormat> = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    fun today(): String = formatDate(System.currentTimeMillis())

    fun formatDate(timeMillis: Long): String = keyFormatter.get()!!.format(Date(timeMillis))

    fun shiftDays(dateKey: String, offsetDays: Int): String {
        val cal = toCalendar(dateKey)
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return formatDate(cal.timeInMillis)
    }

    fun toCalendar(dateKey: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { keyFormatter.get()!!.parse(dateKey) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        return cal
    }

    fun dayBitForDate(dateKey: String): Int {
        return DaysMask.fromCalendarDay(toCalendar(dateKey).get(Calendar.DAY_OF_WEEK))
    }

    fun friendlyDateLabel(dateKey: String): String {
        val todayKey = today()
        return when (dateKey) {
            todayKey -> "Today"
            shiftDays(todayKey, -1) -> "Yesterday"
            shiftDays(todayKey, 1) -> "Tomorrow"
            else -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(toCalendar(dateKey).time)
        }
    }

    fun monthYearLabel(dateKey: String): String {
        return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(toCalendar(dateKey).time)
    }

    fun shortWeekday(dateKey: String): String {
        return SimpleDateFormat("EEE", Locale.getDefault()).format(toCalendar(dateKey).time)
    }

    fun dayNumber(dateKey: String): String {
        return toCalendar(dateKey).get(Calendar.DAY_OF_MONTH).toString()
    }

    fun formatTime(hour: Int, minute: Int, use24Hour: Boolean): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
        }
        val pattern = if (use24Hour) "HH:mm" else "h:mm a"
        return SimpleDateFormat(pattern, Locale.getDefault()).format(cal.time)
    }

    fun formatTimestamp(millis: Long): String {
        if (millis <= 0L) return "Never"
        return SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()).format(Date(millis))
    }
}
