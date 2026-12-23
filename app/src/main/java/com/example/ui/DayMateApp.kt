package com.example.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ActivityEntity
import com.example.data.DateKeys
import com.example.data.ScheduleEntity
import com.example.notifications.NotificationChannels
import com.example.ui.components.ActivityEditorSheet
import com.example.ui.components.ScheduleEditorSheet
import com.example.ui.screens.ProgressScreen
import com.example.ui.screens.RemindersScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.DayMateTheme
import kotlinx.coroutines.flow.collectLatest

enum class DayMateTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    TODAY("Today", Icons.Filled.Today, Icons.Outlined.Today, "nav_today"),
    REMINDERS("Reminders", Icons.Filled.Alarm, Icons.Outlined.Alarm, "nav_reminders"),
    PROGRESS("Progress", Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_progress"),
    SETTINGS("Settings", Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings")
}

private data class StarterPrefill(
    val title: String,
    val category: String,
    val iconKey: String,
    val colorKey: String
)

@Composable
fun DayMateApp(viewModel: DayMateViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val pendingRestore by viewModel.pendingRestore.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentTab by remember { mutableStateOf(DayMateTab.TODAY) }

    // Return to Today tab on system back when on a secondary tab
    BackHandler(enabled = currentTab != DayMateTab.TODAY) {
        currentTab = DayMateTab.TODAY
    }

    // Notification permission tracking
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationChannels.hasNotificationPermission(context))
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    // Zero-permission SAF Backup / Restore launchers
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportBackupToUri(uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.prepareRestoreFromUri(uri)
    }

    // Editor sheets state
    var showActivitySheet by remember { mutableStateOf(false) }
    var editingActivity by remember { mutableStateOf<ActivityEntity?>(null) }
    var starterPrefill by remember { mutableStateOf<StarterPrefill?>(null) }

    var showScheduleSheet by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<ScheduleEntity?>(null) }
    var schedulePreselectedActivityId by remember { mutableStateOf<Long?>(null) }
    var scheduleInitialMode by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collectLatest { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    DayMateTheme(themeMode = uiState.preferences.themeMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Row(modifier = Modifier.fillMaxSize()) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                    ) {
                        DayMateTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Scaffold(
                    modifier = Modifier.weight(1f),
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                    containerColor = MaterialTheme.colorScheme.background,
                    floatingActionButton = {
                        when (currentTab) {
                            DayMateTab.TODAY -> {
                                ExtendedFloatingActionButton(
                                    onClick = {
                                        editingActivity = null
                                        starterPrefill = null
                                        showActivitySheet = true
                                    },
                                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                    text = { Text("Activity") },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.testTag("fab_add_activity")
                                )
                            }
                            DayMateTab.REMINDERS -> {
                                if (uiState.activities.isNotEmpty()) {
                                    ExtendedFloatingActionButton(
                                        onClick = {
                                            editingSchedule = null
                                            schedulePreselectedActivityId = uiState.activities.firstOrNull()?.id
                                            scheduleInitialMode = uiState.preferences.defaultAlertMode
                                            showScheduleSheet = true
                                        },
                                        icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                                        text = { Text("Schedule") },
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.testTag("fab_add_schedule")
                                    )
                                }
                            }
                            else -> {}
                        }
                    },
                    bottomBar = {
                        if (!useRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                DayMateTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label) },
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding: PaddingValues ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        when (currentTab) {
                            DayMateTab.TODAY -> TodayScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onSelectDate = viewModel::selectDate,
                                onSelectFilter = viewModel::selectTodayFilter,
                                onToggleDone = { viewModel.toggleActivityDone(it) },
                                onToggleSkipped = { viewModel.toggleActivitySkipped(it) },
                                onSaveNote = { activityId, status, note ->
                                    viewModel.saveRecordNote(activityId, uiState.selectedDateKey, status, note)
                                },
                                onAddActivity = {
                                    editingActivity = null
                                    starterPrefill = null
                                    showActivitySheet = true
                                },
                                onAddStarterIdea = { title, category, iconKey, colorKey ->
                                    editingActivity = null
                                    starterPrefill = StarterPrefill(title, category, iconKey, colorKey)
                                    showActivitySheet = true
                                },
                                onEditActivity = { activity ->
                                    editingActivity = activity
                                    starterPrefill = null
                                    showActivitySheet = true
                                },
                                onAddScheduleForActivity = { activityId ->
                                    editingSchedule = null
                                    schedulePreselectedActivityId = activityId
                                    scheduleInitialMode = uiState.preferences.defaultAlertMode
                                    showScheduleSheet = true
                                },
                                onDeleteActivity = { activity ->
                                    viewModel.deleteActivity(activity.id, activity.title)
                                }
                            )

                            DayMateTab.REMINDERS -> RemindersScreen(
                                uiState = uiState,
                                hasNotificationPermission = hasNotificationPermission,
                                contentPadding = innerPadding,
                                onRequestNotificationPermission = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                },
                                onAddScheduleWithMode = { mode ->
                                    editingSchedule = null
                                    schedulePreselectedActivityId = uiState.activities.firstOrNull()?.id
                                    scheduleInitialMode = mode
                                    showScheduleSheet = true
                                },
                                onEditSchedule = { schedule ->
                                    editingSchedule = schedule
                                    schedulePreselectedActivityId = schedule.activityId
                                    scheduleInitialMode = schedule.alertMode
                                    showScheduleSheet = true
                                },
                                onToggleSchedule = viewModel::toggleScheduleEnabled,
                                onDeleteSchedule = viewModel::deleteSchedule,
                                onTestSilent = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.sendTestSilentReminder()
                                    }
                                },
                                onTestAlarm = {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.sendTestSoundAlarm()
                                    }
                                },
                                onAddActivityFirst = {
                                    editingActivity = null
                                    starterPrefill = null
                                    showActivitySheet = true
                                }
                            )

                            DayMateTab.PROGRESS -> ProgressScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onSelectProgressDate = viewModel::selectProgressDate,
                                onDeleteRecord = viewModel::deleteRecord
                            )

                            DayMateTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                contentPadding = innerPadding,
                                onUpdatePreference = viewModel::updatePreference,
                                onExportBackup = {
                                    val stamp = DateKeys.today()
                                    exportLauncher.launch("daymate_backup_$stamp.json")
                                },
                                onImportBackup = {
                                    importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                                },
                                onClearAllData = viewModel::clearAllData
                            )
                        }
                    }
                }
            }

            if (showActivitySheet) {
                ActivityEditorSheet(
                    initialActivity = editingActivity,
                    prefillTitle = starterPrefill?.title.orEmpty(),
                    prefillCategory = starterPrefill?.category ?: "Personal",
                    prefillIcon = starterPrefill?.iconKey ?: "check",
                    prefillColor = starterPrefill?.colorKey ?: "teal",
                    onDismiss = { showActivitySheet = false },
                    onSave = { title, category, notes, colorKey, iconKey, addReminderAfter ->
                        val currentId = editingActivity?.id ?: 0L
                        showActivitySheet = false
                        viewModel.saveActivity(
                            id = currentId,
                            title = title,
                            category = category,
                            notes = notes,
                            colorKey = colorKey,
                            iconKey = iconKey,
                            onSaved = if (addReminderAfter) { savedId ->
                                editingSchedule = null
                                schedulePreselectedActivityId = savedId
                                scheduleInitialMode = uiState.preferences.defaultAlertMode
                                showScheduleSheet = true
                            } else null
                        )
                    },
                    onDelete = editingActivity?.let { activity ->
                        {
                            showActivitySheet = false
                            viewModel.deleteActivity(activity.id, activity.title)
                        }
                    }
                )
            }

            if (showScheduleSheet && uiState.activities.isNotEmpty()) {
                ScheduleEditorSheet(
                    activities = uiState.activities,
                    initialSchedule = editingSchedule,
                    preselectedActivityId = schedulePreselectedActivityId,
                    defaultAlertMode = scheduleInitialMode ?: uiState.preferences.defaultAlertMode,
                    use24Hour = uiState.preferences.use24Hour,
                    onDismiss = { showScheduleSheet = false },
                    onSave = { id, activityId, hour, minute, daysMask, alertMode, label, isEnabled ->
                        showScheduleSheet = false
                        viewModel.saveSchedule(
                            id = id,
                            activityId = activityId,
                            hour = hour,
                            minute = minute,
                            daysMask = daysMask,
                            alertMode = alertMode,
                            label = label,
                            isEnabled = isEnabled
                        )
                    },
                    onDelete = editingSchedule?.let { schedule ->
                        {
                            showScheduleSheet = false
                            viewModel.deleteSchedule(schedule)
                        }
                    }
                )
            }

            pendingRestore?.let { payload ->
                AlertDialog(
                    onDismissRequest = viewModel::cancelPendingRestore,
                    title = { Text("Restore DayMate backup?") },
                    text = {
                        Text(
                            "Found ${payload.activities.size} activities, ${payload.schedules.size} schedules, and ${payload.records.size} tracker records exported on ${DateKeys.formatTimestamp(payload.exportedAt)}.\n\nChoose whether to replace all current local data or merge this backup into it."
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = { viewModel.confirmRestore(replaceExisting = true) },
                            modifier = Modifier.testTag("confirm_restore_replace")
                        ) {
                            Text("Replace all")
                        }
                    },
                    dismissButton = {
                        Row {
                            OutlinedButton(
                                onClick = { viewModel.confirmRestore(replaceExisting = false) },
                                modifier = Modifier.testTag("confirm_restore_merge")
                            ) {
                                Text("Merge")
                            }
                            TextButton(onClick = viewModel::cancelPendingRestore) {
                                Text("Cancel")
                            }
                        }
                    }
                )
            }
        }
    }
}
