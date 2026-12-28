package com.irinthekkan.birthdayreminder.ui

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.irinthekkan.birthdayreminder.calendar.CalendarIntentHelper
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.reminder.NotificationHelper
import com.irinthekkan.birthdayreminder.ui.screens.AddEditEventSheet
import com.irinthekkan.birthdayreminder.ui.screens.CalendarScreen
import com.irinthekkan.birthdayreminder.ui.screens.SettingsBackupScreen
import com.irinthekkan.birthdayreminder.ui.screens.UpcomingScreen
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    CALENDAR("Calendar"),
    UPCOMING("Upcoming"),
    BACKUP("Backup")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainApp(
    openBackupInitially: Boolean = false,
    viewModel: MainViewModel = viewModel()
) {
    val context = LocalContext.current
    val events by viewModel.events.collectAsStateWithLifecycle()
    val backupState by viewModel.backupState.collectAsStateWithLifecycle()

    var currentTab by remember(openBackupInitially) {
        mutableStateOf(if (openBackupInitially) AppTab.BACKUP else AppTab.CALENDAR)
    }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingEvent by remember { mutableStateOf<SpecialEvent?>(null) }
    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var showShareConfirmDialog by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportBackupToUri(uri)
        }
    }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            pendingImportUri = uri
        }
    }

    val handleAddToCalendar: (SpecialEvent) -> Unit = { event ->
        val opened = CalendarIntentHelper.openAddToCalendar(context, event)
        if (!opened) {
            scope.launch {
                snackbarHostState.showSnackbar("No calendar app found on this device.")
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (currentTab) {
                            AppTab.CALENDAR -> "Birthday Reminder"
                            AppTab.UPCOMING -> "Upcoming Dates"
                            AppTab.BACKUP -> "Backup & Settings"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (currentTab != AppTab.BACKUP) {
                FloatingActionButton(
                    onClick = {
                        editingEvent = null
                        showAddEditSheet = true
                    }
                ) {
                    Icon(Icons.Outlined.Add, contentDescription = "Add special date")
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = currentTab == AppTab.CALENDAR,
                    onClick = { currentTab = AppTab.CALENDAR },
                    icon = { Icon(Icons.Outlined.CalendarMonth, contentDescription = null) },
                    label = { Text(AppTab.CALENDAR.label) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.UPCOMING,
                    onClick = { currentTab = AppTab.UPCOMING },
                    icon = { Icon(Icons.Outlined.FormatListBulleted, contentDescription = null) },
                    label = { Text(AppTab.UPCOMING.label) }
                )
                NavigationBarItem(
                    selected = currentTab == AppTab.BACKUP,
                    onClick = { currentTab = AppTab.BACKUP },
                    icon = { Icon(Icons.Outlined.CloudUpload, contentDescription = null) },
                    label = { Text(AppTab.BACKUP.label) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (currentTab) {
                AppTab.CALENDAR -> {
                    CalendarScreen(
                        events = events,
                        backupState = backupState,
                        onEventClick = { event ->
                            editingEvent = event
                            showAddEditSheet = true
                        },
                        onAddToCalendar = handleAddToCalendar,
                        onOpenBackupTab = { currentTab = AppTab.BACKUP },
                        onDismissBackupBanner = { viewModel.dismissBackupBanner() }
                    )
                }
                AppTab.UPCOMING -> {
                    UpcomingScreen(
                        events = events,
                        backupState = backupState,
                        onEventClick = { event ->
                            editingEvent = event
                            showAddEditSheet = true
                        },
                        onAddToCalendar = handleAddToCalendar,
                        onOpenBackupTab = { currentTab = AppTab.BACKUP },
                        onDismissBackupBanner = { viewModel.dismissBackupBanner() }
                    )
                }
                AppTab.BACKUP -> {
                    SettingsBackupScreen(
                        eventCount = events.size,
                        backupState = backupState,
                        hasNotificationPermission = hasNotificationPermission,
                        onRequestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onExportJsonBackup = {
                            exportJsonLauncher.launch(viewModel.suggestedBackupFileName())
                        },
                        onShareJsonBackup = {
                            viewModel.prepareShareBackupUri { shareUri ->
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "application/json"
                                    putExtra(Intent.EXTRA_STREAM, shareUri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(
                                    Intent.createChooser(shareIntent, "Save or share JSON backup")
                                )
                                showShareConfirmDialog = true
                            }
                        },
                        onImportJsonBackup = {
                            importJsonLauncher.launch(arrayOf("application/json", "*/*"))
                        },
                        onToggleNotifications = { enabled ->
                            viewModel.setNotificationsEnabled(enabled)
                            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onChangeDefaultTime = { hour, minute ->
                            viewModel.setDefaultReminderTime(hour, minute)
                        }
                    )
                }
            }
        }
    }

    if (showAddEditSheet) {
        AddEditEventSheet(
            existingEvent = editingEvent,
            defaultReminderHour = backupState.defaultReminderHour,
            defaultReminderMinute = backupState.defaultReminderMinute,
            onDismiss = {
                showAddEditSheet = false
                editingEvent = null
            },
            onSave = { event, openCalendar ->
                viewModel.saveEvent(event) { saved ->
                    if (openCalendar) {
                        handleAddToCalendar(saved)
                    }
                }
                showAddEditSheet = false
                editingEvent = null
            },
            onDelete = { event ->
                viewModel.deleteEvent(event)
                showAddEditSheet = false
                editingEvent = null
            }
        )
    }

    if (pendingImportUri != null) {
        val uri = pendingImportUri!!
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            title = { Text("Import JSON Backup") },
            text = {
                Text("Do you want to merge new dates into your existing list, or replace everything with this backup?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        viewModel.importBackupFromUri(uri, replaceExisting = false)
                    }
                ) {
                    Text("Merge")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        pendingImportUri = null
                        viewModel.importBackupFromUri(uri, replaceExisting = true)
                    }
                ) {
                    Text("Replace All")
                }
            }
        )
    }

    if (showShareConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showShareConfirmDialog = false },
            title = { Text("Backup uploaded?") },
            text = {
                Text("If you finished saving the JSON file to Google Drive / Cloud, mark this backup complete to stop the 7-day reminder.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showShareConfirmDialog = false
                        viewModel.markBackupDoneAfterShare()
                    }
                ) {
                    Text("Yes, mark backed up")
                }
            },
            dismissButton = {
                TextButton(onClick = { showShareConfirmDialog = false }) {
                    Text("Not yet")
                }
            }
        )
    }
}
