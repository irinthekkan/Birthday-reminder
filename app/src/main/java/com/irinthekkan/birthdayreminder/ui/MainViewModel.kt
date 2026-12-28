package com.irinthekkan.birthdayreminder.ui

import android.app.Application
import android.net.Uri
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.irinthekkan.birthdayreminder.BirthdayReminderApp
import com.irinthekkan.birthdayreminder.data.backup.JsonBackupManager
import com.irinthekkan.birthdayreminder.data.local.BackupState
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.reminder.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val repository = (application as BirthdayReminderApp).repository

    val events: StateFlow<List<SpecialEvent>> = repository.allEventsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val backupState: StateFlow<BackupState> = repository.backupStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BackupState())

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    fun saveEvent(
        event: SpecialEvent,
        onSaved: ((SpecialEvent) -> Unit)? = null
    ) {
        viewModelScope.launch {
            val saved = if (event.id == 0L) {
                val inserted = repository.addEvent(event)
                val state = repository.getBackupState()
                if (state.notificationsEnabled) {
                    ReminderScheduler.scheduleDailyBackupReminder(
                        context = appContext,
                        hour = state.defaultReminderHour,
                        minute = state.defaultReminderMinute
                    )
                }
                _messages.emit("Saved. Backup reminder active for 7 days.")
                inserted
            } else {
                val updated = repository.updateEvent(event)
                _messages.emit("Updated ${updated.name}")
                updated
            }

            if (repository.getBackupState().notificationsEnabled) {
                ReminderScheduler.scheduleEvent(appContext, saved)
            }
            onSaved?.invoke(saved)
        }
    }

    fun deleteEvent(event: SpecialEvent) {
        viewModelScope.launch {
            ReminderScheduler.cancelEvent(appContext, event.id)
            repository.deleteEvent(event)
            _messages.emit("Deleted ${event.name}")
        }
    }

    fun dismissBackupBanner() {
        viewModelScope.launch {
            repository.dismissBackupBanner()
        }
    }

    fun setDefaultReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            repository.setDefaultReminderTime(hour, minute)
            val state = repository.getBackupState()
            if (state.notificationsEnabled && state.isReminderActive()) {
                ReminderScheduler.scheduleDailyBackupReminder(appContext, hour, minute)
            }
            _messages.emit("Default reminder time set to %02d:%02d".format(hour, minute))
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repository.setNotificationsEnabled(enabled)
            val allEvents = repository.getAllEvents()
            if (enabled) {
                ReminderScheduler.rescheduleAllEvents(appContext, allEvents)
                val state = repository.getBackupState()
                if (state.isReminderActive()) {
                    ReminderScheduler.scheduleDailyBackupReminder(
                        appContext,
                        state.defaultReminderHour,
                        state.defaultReminderMinute
                    )
                }
            } else {
                ReminderScheduler.cancelAllEvents(appContext, allEvents)
                ReminderScheduler.cancelBackupReminder(appContext)
            }
        }
    }

    fun exportBackupToUri(uri: Uri) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val allEvents = repository.getAllEvents()
                    val jsonString = JsonBackupManager.encode(allEvents)
                    appContext.contentResolver.openOutputStream(uri)?.use { stream ->
                        stream.write(jsonString.toByteArray(Charsets.UTF_8))
                        stream.flush()
                    } ?: error("Unable to open destination file.")
                    allEvents.size
                }
            }

            result.onSuccess { count ->
                repository.markBackupCompleted()
                ReminderScheduler.cancelBackupReminder(appContext)
                _messages.emit("Backed up $count dates to JSON")
            }.onFailure { err ->
                _messages.emit("Export failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun prepareShareBackupUri(onReady: (Uri) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val allEvents = repository.getAllEvents()
                    val jsonString = JsonBackupManager.encode(allEvents)
                    val backupDir = File(appContext.cacheDir, "backups").apply { mkdirs() }
                    val fileName = suggestedBackupFileName()
                    val file = File(backupDir, fileName)
                    file.writeText(jsonString, Charsets.UTF_8)
                    FileProvider.getUriForFile(
                        appContext,
                        "${appContext.packageName}.fileprovider",
                        file
                    )
                }
            }

            result.onSuccess { uri ->
                onReady(uri)
            }.onFailure { err ->
                _messages.emit("Share failed: ${err.localizedMessage ?: "Unknown error"}")
            }
        }
    }

    fun markBackupDoneAfterShare() {
        viewModelScope.launch {
            repository.markBackupCompleted()
            ReminderScheduler.cancelBackupReminder(appContext)
            _messages.emit("Backup marked complete")
        }
    }

    fun importBackupFromUri(uri: Uri, replaceExisting: Boolean) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = appContext.contentResolver.openInputStream(uri)?.use { stream ->
                        stream.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("Unable to read selected file.")

                    val decoded = JsonBackupManager.decode(raw).getOrThrow()
                    if (replaceExisting) {
                        val old = repository.getAllEvents()
                        ReminderScheduler.cancelAllEvents(appContext, old)
                        repository.replaceAllEvents(decoded)
                        decoded.size
                    } else {
                        repository.mergeEvents(decoded)
                    }
                }
            }

            result.onSuccess { importedCount ->
                if (repository.getBackupState().notificationsEnabled) {
                    ReminderScheduler.rescheduleAllEvents(appContext, repository.getAllEvents())
                }
                val verb = if (replaceExisting) "Restored" else "Imported"
                _messages.emit("$verb $importedCount dates")
            }.onFailure { err ->
                _messages.emit("Import failed: ${err.localizedMessage ?: "Invalid JSON backup"}")
            }
        }
    }

    fun suggestedBackupFileName(): String {
        val date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
        return "birthday-reminder-backup-$date.json"
    }
}
