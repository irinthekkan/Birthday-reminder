package com.irinthekkan.birthdayreminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.irinthekkan.birthdayreminder.data.local.AppDatabase
import com.irinthekkan.birthdayreminder.data.local.BackupPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (
            action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED
        ) {
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val backupPrefs = BackupPreferences(context)
                val backupState = backupPrefs.getState()
                if (!backupState.notificationsEnabled) return@launch

                val events = AppDatabase.getInstance(context).specialEventDao().getAllEvents()
                ReminderScheduler.rescheduleAllEvents(context, events)

                if (backupState.isReminderActive()) {
                    ReminderScheduler.scheduleDailyBackupReminder(
                        context = context,
                        hour = backupState.defaultReminderHour,
                        minute = backupState.defaultReminderMinute
                    )
                } else {
                    ReminderScheduler.cancelBackupReminder(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
