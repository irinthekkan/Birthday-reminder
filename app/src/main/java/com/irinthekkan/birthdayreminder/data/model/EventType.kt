package com.irinthekkan.birthdayreminder.data.model

import kotlinx.serialization.Serializable

@Serializable
enum class EventType(val displayName: String, val shortLabel: String) {
    BIRTHDAY("Birthday", "Bday"),
    ANNIVERSARY("Anniversary", "Anniv"),
    SPECIAL_DATE("Special Date", "Special");

    companion object {
        fun fromName(name: String): EventType {
            return entries.firstOrNull { it.name == name } ?: SPECIAL_DATE
        }
    }
}
