package com.irinthekkan.birthdayreminder.data.model

import kotlinx.serialization.Serializable

@Serializable
data class BackupPayload(
    val version: Int = CURRENT_VERSION,
    val app: String = "BirthdayReminder",
    val exportedAt: String,
    val events: List<BackupEventDto>
) {
    companion object {
        const val CURRENT_VERSION = 1
    }
}

@Serializable
data class BackupEventDto(
    val type: EventType,
    val name: String,
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val showCount: Boolean = true,
    val manualCount: Int? = null,
    val reminderDaysBefore: List<Int> = listOf(0, 1),
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val notes: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun toEntity(): SpecialEvent {
        val now = System.currentTimeMillis()
        return SpecialEvent(
            id = 0,
            type = type.name,
            name = name.trim(),
            day = day,
            month = month,
            year = year,
            showCount = showCount,
            manualCount = manualCount,
            reminderDaysBeforeCsv = SpecialEvent.formatReminderDays(reminderDaysBefore),
            reminderHour = reminderHour.coerceIn(0, 23),
            reminderMinute = reminderMinute.coerceIn(0, 59),
            notes = notes.trim(),
            createdAt = if (createdAt > 0L) createdAt else now,
            updatedAt = if (updatedAt > 0L) updatedAt else now
        )
    }

    companion object {
        fun fromEntity(event: SpecialEvent): BackupEventDto {
            return BackupEventDto(
                type = event.eventType,
                name = event.name,
                day = event.day,
                month = event.month,
                year = event.year,
                showCount = event.showCount,
                manualCount = event.manualCount,
                reminderDaysBefore = event.reminderDaysBefore,
                reminderHour = event.reminderHour,
                reminderMinute = event.reminderMinute,
                notes = event.notes,
                createdAt = event.createdAt,
                updatedAt = event.updatedAt
            )
        }
    }
}
