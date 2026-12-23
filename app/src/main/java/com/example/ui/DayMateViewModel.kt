package com.example.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ActivityEntity
import com.example.data.AlertModes
import com.example.data.BackupManager
import com.example.data.BackupPayload
import com.example.data.DatabaseCounts
import com.example.data.DateKeys
import com.example.data.DayMateDatabase
import com.example.data.DayMateRepository
import com.example.data.PreferenceKeys
import com.example.data.ScheduleEntity
import com.example.data.TrackerRecordEntity
import com.example.data.TrackerStatuses
import com.example.data.UserPreferences
import com.example.notifications.NotificationChannels
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TodayFilter(val label: String) {
    ALL("All"),
    REMAINING("Remaining"),
    DONE("Done")
}

data class DailyBarStat(
    val dateKey: String,
    val label: String,
    val doneCount: Int,
    val totalCount: Int
)

data class ActivityProgressStat(
    val activity: ActivityEntity,
    val totalDone: Int,
    val last14DaysDone: Int,
    val currentStreak: Int
)

data class DayMateUiState(
    val activities: List<ActivityEntity> = emptyList(),
    val schedules: List<ScheduleEntity> = emptyList(),
    val records: List<TrackerRecordEntity> = emptyList(),
    val preferences: UserPreferences = UserPreferences(),
    val selectedDateKey: String = DateKeys.today(),
    val todayFilter: TodayFilter = TodayFilter.ALL,
    val selectedProgressDateKey: String = DateKeys.today(),
    val counts: DatabaseCounts = DatabaseCounts(),
    val currentStreak: Int = 0,
    val bestStreak: Int = 0,
    val totalDoneAllTime: Int = 0,
    val weeklyBars: List<DailyBarStat> = emptyList(),
    val activityStats: List<ActivityProgressStat> = emptyList(),
    val isLoaded: Boolean = false
)

class DayMateViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = DayMateRepository(
        DayMateDatabase.getInstance(application).dayMateDao()
    )

    private val _selectedDateKey = MutableStateFlow(DateKeys.today())
    private val _todayFilter = MutableStateFlow(TodayFilter.ALL)
    private val _selectedProgressDateKey = MutableStateFlow(DateKeys.today())

    private val _pendingRestore = MutableStateFlow<BackupPayload?>(null)
    val pendingRestore: StateFlow<BackupPayload?> = _pendingRestore.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    val uiState: StateFlow<DayMateUiState> = combine(
        repository.activeActivities,
        repository.allSchedules,
        repository.allRecords,
        repository.preferences,
        _selectedDateKey,
        _todayFilter,
        _selectedProgressDateKey
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val activities = values[0] as List<ActivityEntity>
        @Suppress("UNCHECKED_CAST")
        val schedules = values[1] as List<ScheduleEntity>
        @Suppress("UNCHECKED_CAST")
        val records = values[2] as List<TrackerRecordEntity>
        val prefs = values[3] as UserPreferences
        val selectedDate = values[4] as String
        val filter = values[5] as TodayFilter
        val progressDate = values[6] as String

        val todayKey = DateKeys.today()
        val doneDatesSet = records
            .filter { it.status == TrackerStatuses.DONE }
            .map { it.dateKey }
            .toSet()

        val currentStreak = computeCurrentStreak(doneDatesSet, todayKey)
        val bestStreak = computeBestStreak(doneDatesSet)
        val totalDone = records.count { it.status == TrackerStatuses.DONE }

        val activeActivityCount = activities.size.coerceAtLeast(1)
        val weeklyBars = (-6..0).map { offset ->
            val dk = DateKeys.shiftDays(todayKey, offset)
            val doneForDay = records.count { it.dateKey == dk && it.status == TrackerStatuses.DONE }
            DailyBarStat(
                dateKey = dk,
                label = if (offset == 0) "Today" else DateKeys.shortWeekday(dk),
                doneCount = doneForDay,
                totalCount = if (activities.isEmpty()) 0 else activeActivityCount
            )
        }

        val last14Keys = (-13..0).map { DateKeys.shiftDays(todayKey, it) }.toSet()
        val recordsByActivity = records
            .filter { it.status == TrackerStatuses.DONE }
            .groupBy { it.activityId }

        val activityStats = activities.map { activity ->
            val doneRecs = recordsByActivity[activity.id].orEmpty()
            val doneDates = doneRecs.map { it.dateKey }.toSet()
            ActivityProgressStat(
                activity = activity,
                totalDone = doneRecs.size,
                last14DaysDone = doneDates.count { it in last14Keys },
                currentStreak = computeCurrentStreak(doneDates, todayKey)
            )
        }.sortedByDescending { it.last14DaysDone }

        DayMateUiState(
            activities = activities,
            schedules = schedules,
            records = records,
            preferences = prefs,
            selectedDateKey = selectedDate,
            todayFilter = filter,
            selectedProgressDateKey = progressDate,
            counts = DatabaseCounts(
                activities = activities.size,
                schedules = schedules.size,
                records = records.size
            ),
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            totalDoneAllTime = totalDone,
            weeklyBars = weeklyBars,
            activityStats = activityStats,
            isLoaded = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = DayMateUiState()
    )

    fun selectDate(dateKey: String) {
        _selectedDateKey.value = dateKey
    }

    fun selectTodayFilter(filter: TodayFilter) {
        _todayFilter.value = filter
    }

    fun selectProgressDate(dateKey: String) {
        _selectedProgressDateKey.value = dateKey
    }

    fun toggleActivityDone(activityId: Long, dateKey: String = _selectedDateKey.value) {
        viewModelScope.launch {
            repository.toggleActivityDone(activityId, dateKey)
        }
    }

    fun toggleActivitySkipped(activityId: Long, dateKey: String = _selectedDateKey.value) {
        viewModelScope.launch {
            repository.markActivitySkipped(activityId, dateKey)
        }
    }

    fun saveRecordNote(activityId: Long, dateKey: String, status: String, note: String) {
        viewModelScope.launch {
            repository.saveRecordNote(activityId, dateKey, status, note)
            _messages.tryEmit("Note saved locally.")
        }
    }

    fun deleteRecord(recordId: Long) {
        viewModelScope.launch {
            repository.deleteRecordById(recordId)
            _messages.tryEmit("Check-in removed.")
        }
    }

    fun saveActivity(
        id: Long,
        title: String,
        category: String,
        notes: String,
        colorKey: String,
        iconKey: String,
        onSaved: ((Long) -> Unit)? = null
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch {
            val savedId = repository.saveActivity(
                ActivityEntity(
                    id = id,
                    title = cleanTitle,
                    category = category.trim().ifBlank { "Personal" },
                    notes = notes.trim(),
                    colorKey = colorKey,
                    iconKey = iconKey
                )
            )
            _messages.tryEmit(if (id == 0L) "Added \"$cleanTitle\"" else "Updated \"$cleanTitle\"")
            onSaved?.invoke(savedId)
        }
    }

    fun deleteActivity(activityId: Long, title: String) {
        viewModelScope.launch {
            // Cancel any associated alarms before cascade delete
            uiState.value.schedules
                .filter { it.activityId == activityId }
                .forEach { ReminderScheduler.cancel(getApplication(), it.id) }
            repository.deleteActivityById(activityId)
            _messages.tryEmit("Deleted \"$title\"")
        }
    }

    fun saveSchedule(
        id: Long,
        activityId: Long,
        hour: Int,
        minute: Int,
        daysMask: Int,
        alertMode: String,
        label: String,
        isEnabled: Boolean
    ) {
        viewModelScope.launch {
            val entity = ScheduleEntity(
                id = id,
                activityId = activityId,
                hour = hour.coerceIn(0, 23),
                minute = minute.coerceIn(0, 59),
                daysMask = daysMask,
                alertMode = if (alertMode == AlertModes.ALARM) AlertModes.ALARM else AlertModes.SILENT,
                label = label.trim(),
                isEnabled = isEnabled
            )
            val savedId = repository.saveSchedule(entity)
            val persisted = entity.copy(id = savedId)
            ReminderScheduler.schedule(getApplication(), persisted)
            val modeText = if (persisted.alertMode == AlertModes.ALARM) "Sound alarm" else "Silent reminder"
            val timeText = DateKeys.formatTime(persisted.hour, persisted.minute, uiState.value.preferences.use24Hour)
            _messages.tryEmit("$modeText set for $timeText")
        }
    }

    fun toggleScheduleEnabled(schedule: ScheduleEntity, enabled: Boolean) {
        viewModelScope.launch {
            repository.setScheduleEnabled(schedule.id, enabled)
            val updated = schedule.copy(isEnabled = enabled)
            if (enabled) {
                ReminderScheduler.schedule(getApplication(), updated)
            } else {
                ReminderScheduler.cancel(getApplication(), schedule.id)
            }
        }
    }

    fun deleteSchedule(schedule: ScheduleEntity) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), schedule.id)
            repository.deleteScheduleById(schedule.id)
            _messages.tryEmit("Reminder removed.")
        }
    }

    fun sendTestSilentReminder() {
        val ctx = getApplication<Application>()
        if (!NotificationChannels.hasNotificationPermission(ctx)) {
            _messages.tryEmit("Allow notification permission first to preview alerts.")
            return
        }
        NotificationChannels.showSilentReminder(
            context = ctx,
            notificationId = 999001,
            activityId = 0L,
            title = "DayMate · Silent preview",
            body = "Gentle check-in delivered with zero sound or vibration."
        )
        _messages.tryEmit("Silent reminder sent.")
    }

    fun sendTestSoundAlarm() {
        val ctx = getApplication<Application>()
        if (!NotificationChannels.hasNotificationPermission(ctx)) {
            _messages.tryEmit("Allow notification permission first to preview alarms.")
            return
        }
        NotificationChannels.showSoundAlarm(
            context = ctx,
            notificationId = 999002,
            activityId = 0L,
            title = "DayMate · Alarm preview",
            body = "Audible alarm alert using your separate Sound Alarms channel.",
            vibrate = uiState.value.preferences.alarmVibration
        )
        _messages.tryEmit("Sound alarm preview sent.")
    }

    fun updatePreference(key: String, value: String) {
        viewModelScope.launch {
            repository.setPreference(key, value)
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val payload = repository.exportBackupPayload()
            val result = BackupManager.writeToUri(getApplication(), uri, payload)
            result.onSuccess { count ->
                repository.setPreference(
                    PreferenceKeys.LAST_BACKUP_AT,
                    System.currentTimeMillis().toString()
                )
                _messages.tryEmit("Backup saved ($count activities, ${payload.schedules.size} schedules).")
            }.onFailure { err ->
                _messages.tryEmit("Backup failed: ${err.message ?: "unknown error"}")
            }
        }
    }

    fun prepareRestoreFromUri(uri: Uri) {
        viewModelScope.launch {
            val result = BackupManager.readFromUri(getApplication(), uri)
            result.onSuccess { payload ->
                _pendingRestore.value = payload
            }.onFailure { err ->
                _messages.tryEmit("Could not read backup: ${err.message ?: "invalid JSON"}")
            }
        }
    }

    fun cancelPendingRestore() {
        _pendingRestore.value = null
    }

    fun confirmRestore(replaceExisting: Boolean) {
        val payload = _pendingRestore.value ?: return
        _pendingRestore.value = null
        viewModelScope.launch {
            // Cancel existing scheduled alarms before restoring
            uiState.value.schedules.forEach { ReminderScheduler.cancel(getApplication(), it.id) }
            repository.restoreBackup(payload, replaceExisting)
            val enabledSchedules = repository.getEnabledSchedulesOnce()
            ReminderScheduler.rescheduleAll(getApplication(), enabledSchedules)
            _messages.tryEmit(
                if (replaceExisting) {
                    "Restored ${payload.activities.size} activities from backup."
                } else {
                    "Merged ${payload.activities.size} activities into your library."
                }
            )
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            uiState.value.schedules.forEach { ReminderScheduler.cancel(getApplication(), it.id) }
            repository.clearAllUserData()
            _messages.tryEmit("All local activities, schedules, and records cleared.")
        }
    }

    private fun computeCurrentStreak(doneDates: Set<String>, todayKey: String): Int {
        if (doneDates.isEmpty()) return 0
        var cursor = if (todayKey in doneDates) todayKey else DateKeys.shiftDays(todayKey, -1)
        if (cursor !in doneDates) return 0
        var streak = 0
        while (cursor in doneDates) {
            streak++
            cursor = DateKeys.shiftDays(cursor, -1)
        }
        return streak
    }

    private fun computeBestStreak(doneDates: Set<String>): Int {
        if (doneDates.isEmpty()) return 0
        val sorted = doneDates.sorted()
        var best = 1
        var run = 1
        for (i in 1 until sorted.size) {
            if (DateKeys.shiftDays(sorted[i - 1], 1) == sorted[i]) {
                run++
                if (run > best) best = run
            } else {
                run = 1
            }
        }
        return best
    }
}
