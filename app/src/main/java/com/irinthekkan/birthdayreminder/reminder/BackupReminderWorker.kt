package com.irinthekkan.birthdayreminder.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.irinthekkan.birthdayreminder.data.local.BackupPreferences

/**
 * Fires once daily after a new entry is added, strictly within the 7-day backup reminder window.
 * Automatically cancels itself once the window expires or a backup completes.
 */
class BackupReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val prefs = BackupPreferences(applicationContext)
        val state = prefs.getState()
        val now = System.currentTimeMillis()

        if (!state.notificationsEnabled || !state.isReminderActive(now)) {
            ReminderScheduler.cancelBackupReminder(applicationContext)
            NotificationHelper.cancelBackupNotification(applicationContext)
            return Result.success()
        }

        val remainingDays = state.remainingReminderDays(now)
        NotificationHelper.showBackupNotification(applicationContext, remainingDays)
        return Result.success()
    }
}
