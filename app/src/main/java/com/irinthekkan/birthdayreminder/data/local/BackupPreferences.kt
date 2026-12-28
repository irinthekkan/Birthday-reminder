package com.irinthekkan.birthdayreminder.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.irinthekkan.birthdayreminder.domain.BackupReminderPolicy
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.backupDataStore: DataStore<Preferences> by preferencesDataStore(name = "backup_prefs")

data class BackupState(
    val lastBackupAtMillis: Long = 0L,
    val hasUnbackedUpChanges: Boolean = false,
    val reminderStartedAtMillis: Long = 0L,
    val reminderExpiresAtMillis: Long = 0L,
    val bannerDismissedForWindowStart: Long = 0L,
    val defaultReminderHour: Int = 9,
    val defaultReminderMinute: Int = 0,
    val notificationsEnabled: Boolean = true
) {
    fun isReminderActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return BackupReminderPolicy.isReminderActive(
            hasUnbackedUpChanges = hasUnbackedUpChanges,
            windowExpiresAtMillis = reminderExpiresAtMillis,
            nowMillis = nowMillis
        )
    }

    fun remainingReminderDays(nowMillis: Long = System.currentTimeMillis()): Int {
        return BackupReminderPolicy.remainingDays(
            hasUnbackedUpChanges = hasUnbackedUpChanges,
            windowExpiresAtMillis = reminderExpiresAtMillis,
            nowMillis = nowMillis
        )
    }

    fun shouldShowBanner(nowMillis: Long = System.currentTimeMillis()): Boolean {
        return isReminderActive(nowMillis) &&
            bannerDismissedForWindowStart != reminderStartedAtMillis
    }
}

class BackupPreferences(private val context: Context) {

    private object Keys {
        val LAST_BACKUP_AT = longPreferencesKey("last_backup_at")
        val HAS_UNBACKED_UP_CHANGES = booleanPreferencesKey("has_unbacked_up_changes")
        val REMINDER_STARTED_AT = longPreferencesKey("backup_reminder_started_at")
        val REMINDER_EXPIRES_AT = longPreferencesKey("backup_reminder_expires_at")
        val BANNER_DISMISSED_FOR = longPreferencesKey("banner_dismissed_for_window")
        val DEFAULT_REMINDER_HOUR = intPreferencesKey("default_reminder_hour")
        val DEFAULT_REMINDER_MINUTE = intPreferencesKey("default_reminder_minute")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
    }

    val backupStateFlow: Flow<BackupState> = context.backupDataStore.data.map { prefs ->
        BackupState(
            lastBackupAtMillis = prefs[Keys.LAST_BACKUP_AT] ?: 0L,
            hasUnbackedUpChanges = prefs[Keys.HAS_UNBACKED_UP_CHANGES] ?: false,
            reminderStartedAtMillis = prefs[Keys.REMINDER_STARTED_AT] ?: 0L,
            reminderExpiresAtMillis = prefs[Keys.REMINDER_EXPIRES_AT] ?: 0L,
            bannerDismissedForWindowStart = prefs[Keys.BANNER_DISMISSED_FOR] ?: 0L,
            defaultReminderHour = (prefs[Keys.DEFAULT_REMINDER_HOUR] ?: 9).coerceIn(0, 23),
            defaultReminderMinute = (prefs[Keys.DEFAULT_REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true
        )
    }

    suspend fun getState(): BackupState = backupStateFlow.first()

    /**
     * Marks that a new entry was added and opens a fresh 7-day backup reminder window.
     */
    suspend fun markNewEntryAdded(nowMillis: Long = System.currentTimeMillis()) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.HAS_UNBACKED_UP_CHANGES] = true
            prefs[Keys.REMINDER_STARTED_AT] = nowMillis
            prefs[Keys.REMINDER_EXPIRES_AT] = BackupReminderPolicy.computeWindowEnd(nowMillis)
        }
    }

    /**
     * Marks a completed backup, clearing unbacked-up changes and stopping reminders immediately.
     */
    suspend fun markBackupCompleted(nowMillis: Long = System.currentTimeMillis()) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.LAST_BACKUP_AT] = nowMillis
            prefs[Keys.HAS_UNBACKED_UP_CHANGES] = false
            prefs[Keys.REMINDER_STARTED_AT] = 0L
            prefs[Keys.REMINDER_EXPIRES_AT] = 0L
            prefs[Keys.BANNER_DISMISSED_FOR] = 0L
        }
    }

    suspend fun dismissBannerForCurrentWindow() {
        context.backupDataStore.edit { prefs ->
            val currentStart = prefs[Keys.REMINDER_STARTED_AT] ?: 0L
            prefs[Keys.BANNER_DISMISSED_FOR] = currentStart
        }
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_REMINDER_HOUR] = hour.coerceIn(0, 23)
            prefs[Keys.DEFAULT_REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.backupDataStore.edit { prefs ->
            prefs[Keys.NOTIFICATIONS_ENABLED] = enabled
        }
    }
}
