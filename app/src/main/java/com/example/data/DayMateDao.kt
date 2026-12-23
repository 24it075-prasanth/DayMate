package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DayMateDao {

    // Activities
    @Query("SELECT * FROM activities WHERE isArchived = 0 ORDER BY createdAt ASC")
    fun observeActiveActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY createdAt ASC")
    fun observeAllActivities(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY createdAt ASC")
    suspend fun getAllActivitiesOnce(): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
    suspend fun getActivityById(id: Long): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivity(activity: ActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertActivities(activities: List<ActivityEntity>)

    @Update
    suspend fun updateActivity(activity: ActivityEntity)

    @Delete
    suspend fun deleteActivity(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE id = :id")
    suspend fun deleteActivityById(id: Long)

    // Schedules
    @Query("SELECT * FROM schedules ORDER BY hour ASC, minute ASC")
    fun observeAllSchedules(): Flow<List<ScheduleEntity>>

    @Query("SELECT * FROM schedules WHERE isEnabled = 1 ORDER BY hour ASC, minute ASC")
    suspend fun getEnabledSchedulesOnce(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules ORDER BY hour ASC, minute ASC")
    suspend fun getAllSchedulesOnce(): List<ScheduleEntity>

    @Query("SELECT * FROM schedules WHERE id = :id LIMIT 1")
    suspend fun getScheduleById(id: Long): ScheduleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedules(schedules: List<ScheduleEntity>)

    @Update
    suspend fun updateSchedule(schedule: ScheduleEntity)

    @Query("UPDATE schedules SET isEnabled = :enabled WHERE id = :id")
    suspend fun setScheduleEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: Long)

    // Tracker records
    @Query("SELECT * FROM tracker_records ORDER BY dateKey DESC, completedAt DESC")
    fun observeAllRecords(): Flow<List<TrackerRecordEntity>>

    @Query("SELECT * FROM tracker_records WHERE dateKey = :dateKey")
    fun observeRecordsForDate(dateKey: String): Flow<List<TrackerRecordEntity>>

    @Query("SELECT * FROM tracker_records ORDER BY dateKey DESC, completedAt DESC")
    suspend fun getAllRecordsOnce(): List<TrackerRecordEntity>

    @Query("SELECT * FROM tracker_records WHERE activityId = :activityId AND dateKey = :dateKey LIMIT 1")
    suspend fun getRecord(activityId: Long, dateKey: String): TrackerRecordEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRecord(record: TrackerRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecords(records: List<TrackerRecordEntity>)

    @Query("DELETE FROM tracker_records WHERE activityId = :activityId AND dateKey = :dateKey")
    suspend fun deleteRecord(activityId: Long, dateKey: String)

    @Query("DELETE FROM tracker_records WHERE id = :id")
    suspend fun deleteRecordById(id: Long)

    // Preferences
    @Query("SELECT * FROM preferences")
    fun observePreferences(): Flow<List<PreferenceEntity>>

    @Query("SELECT * FROM preferences")
    suspend fun getAllPreferencesOnce(): List<PreferenceEntity>

    @Query("SELECT value FROM preferences WHERE `key` = :key LIMIT 1")
    suspend fun getPreferenceValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPreference(preference: PreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setPreferences(preferences: List<PreferenceEntity>)

    // Clear / Restore helpers
    @Query("DELETE FROM tracker_records")
    suspend fun clearRecords()

    @Query("DELETE FROM schedules")
    suspend fun clearSchedules()

    @Query("DELETE FROM activities")
    suspend fun clearActivities()

    @Query("DELETE FROM preferences")
    suspend fun clearPreferences()

    @Transaction
    suspend fun clearAllUserData() {
        clearRecords()
        clearSchedules()
        clearActivities()
    }

    @Transaction
    suspend fun replaceAllWithBackup(payload: BackupPayload) {
        clearRecords()
        clearSchedules()
        clearActivities()
        clearPreferences()

        if (payload.activities.isNotEmpty()) {
            insertActivities(payload.activities)
        }
        val validActivityIds = payload.activities.map { it.id }.toSet()
        val validSchedules = payload.schedules.filter { it.activityId in validActivityIds }
        if (validSchedules.isNotEmpty()) {
            insertSchedules(validSchedules)
        }
        val validRecords = payload.records.filter { it.activityId in validActivityIds }
        if (validRecords.isNotEmpty()) {
            insertRecords(validRecords)
        }
        if (payload.preferences.isNotEmpty()) {
            setPreferences(payload.preferences)
        }
    }

    @Transaction
    suspend fun mergeWithBackup(payload: BackupPayload) {
        val activityIdMap = mutableMapOf<Long, Long>()
        for (activity in payload.activities) {
            val newId = insertActivity(activity.copy(id = 0))
            activityIdMap[activity.id] = newId
        }
        for (schedule in payload.schedules) {
            val mappedActivityId = activityIdMap[schedule.activityId] ?: continue
            insertSchedule(schedule.copy(id = 0, activityId = mappedActivityId))
        }
        for (record in payload.records) {
            val mappedActivityId = activityIdMap[record.activityId] ?: continue
            upsertRecord(record.copy(id = 0, activityId = mappedActivityId))
        }
        if (payload.preferences.isNotEmpty()) {
            setPreferences(payload.preferences)
        }
    }
}
