package com.irinthekkan.birthdayreminder.data.repository

import com.irinthekkan.birthdayreminder.data.local.BackupPreferences
import com.irinthekkan.birthdayreminder.data.local.BackupState
import com.irinthekkan.birthdayreminder.data.local.SpecialEventDao
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import kotlinx.coroutines.flow.Flow

class EventRepository(
    private val eventDao: SpecialEventDao,
    private val backupPreferences: BackupPreferences
) {
    val allEventsFlow: Flow<List<SpecialEvent>> = eventDao.observeAllEvents()
    val backupStateFlow: Flow<BackupState> = backupPreferences.backupStateFlow

    suspend fun getAllEvents(): List<SpecialEvent> = eventDao.getAllEvents()

    suspend fun getEventById(id: Long): SpecialEvent? = eventDao.getEventById(id)

    suspend fun getBackupState(): BackupState = backupPreferences.getState()

    /**
     * Inserts a new event and starts the 7-day backup reminder window.
     */
    suspend fun addEvent(event: SpecialEvent): SpecialEvent {
        val now = System.currentTimeMillis()
        val toInsert = event.copy(createdAt = now, updatedAt = now)
        val id = eventDao.insert(toInsert)
        backupPreferences.markNewEntryAdded(now)
        return toInsert.copy(id = id)
    }

    suspend fun updateEvent(event: SpecialEvent): SpecialEvent {
        val updated = event.copy(updatedAt = System.currentTimeMillis())
        eventDao.update(updated)
        return updated
    }

    suspend fun deleteEvent(event: SpecialEvent) {
        eventDao.delete(event)
    }

    suspend fun replaceAllEvents(events: List<SpecialEvent>) {
        eventDao.deleteAll()
        if (events.isNotEmpty()) {
            eventDao.insertAll(events.map { it.copy(id = 0) })
        }
    }

    suspend fun mergeEvents(events: List<SpecialEvent>): Int {
        if (events.isEmpty()) return 0
        val existing = eventDao.getAllEvents()
        val existingKeys = existing.map {
            Triple(it.type, it.name.trim().lowercase(), Pair(it.month, it.day))
        }.toMutableSet()

        val newItems = events.filter { incoming ->
            val key = Triple(incoming.type, incoming.name.trim().lowercase(), Pair(incoming.month, incoming.day))
            existingKeys.add(key)
        }.map { it.copy(id = 0) }

        if (newItems.isNotEmpty()) {
            eventDao.insertAll(newItems)
        }
        return newItems.size
    }

    suspend fun markBackupCompleted() {
        backupPreferences.markBackupCompleted()
    }

    suspend fun dismissBackupBanner() {
        backupPreferences.dismissBannerForCurrentWindow()
    }

    suspend fun setDefaultReminderTime(hour: Int, minute: Int) {
        backupPreferences.setDefaultReminderTime(hour, minute)
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        backupPreferences.setNotificationsEnabled(enabled)
    }
}
