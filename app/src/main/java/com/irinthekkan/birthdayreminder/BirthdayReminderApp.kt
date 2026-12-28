package com.irinthekkan.birthdayreminder

import android.app.Application
import com.irinthekkan.birthdayreminder.data.local.AppDatabase
import com.irinthekkan.birthdayreminder.data.local.BackupPreferences
import com.irinthekkan.birthdayreminder.data.repository.EventRepository
import com.irinthekkan.birthdayreminder.reminder.NotificationHelper

class BirthdayReminderApp : Application() {

    lateinit var repository: EventRepository
        private set

    override fun onCreate() {
        super.onCreate()
        NotificationHelper.createChannels(this)
        val database = AppDatabase.getInstance(this)
        val backupPreferences = BackupPreferences(this)
        repository = EventRepository(database.specialEventDao(), backupPreferences)
    }
}
