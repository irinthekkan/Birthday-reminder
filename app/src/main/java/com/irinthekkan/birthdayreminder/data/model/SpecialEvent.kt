package com.irinthekkan.birthdayreminder.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "special_events")
data class SpecialEvent(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: String = EventType.BIRTHDAY.name,
    val name: String,
    val day: Int,
    val month: Int,
    val year: Int? = null,
    val showCount: Boolean = true,
    val manualCount: Int? = null,
    val reminderDaysBeforeCsv: String = "0,1",
    val reminderHour: Int = 9,
    val reminderMinute: Int = 0,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val eventType: EventType
        get() = EventType.fromName(type)

    val reminderDaysBefore: List<Int>
        get() = reminderDaysBeforeCsv
            .split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it >= 0 }
            .distinct()
            .sorted()

    companion object {
        fun formatReminderDays(days: Collection<Int>): String {
            return days.filter { it >= 0 }.distinct().sorted().joinToString(",")
        }
    }
}
