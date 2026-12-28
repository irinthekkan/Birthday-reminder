package com.irinthekkan.birthdayreminder.data.backup

import com.irinthekkan.birthdayreminder.data.model.BackupEventDto
import com.irinthekkan.birthdayreminder.data.model.BackupPayload
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

object JsonBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(events: List<SpecialEvent>, now: Instant = Instant.now()): String {
        val payload = BackupPayload(
            version = BackupPayload.CURRENT_VERSION,
            exportedAt = now.toString(),
            events = events.map { BackupEventDto.fromEntity(it) }
        )
        return json.encodeToString(payload)
    }

    fun decode(rawJson: String): Result<List<SpecialEvent>> {
        return runCatching {
            val payload = json.decodeFromString<BackupPayload>(rawJson)
            require(payload.version >= 1) { "Unsupported backup version: ${payload.version}" }
            payload.events.mapNotNull { dto ->
                val cleanName = dto.name.trim()
                if (cleanName.isEmpty() || !DateCalculator.isValidDayMonth(dto.day, dto.month)) {
                    null
                } else {
                    dto.toEntity()
                }
            }
        }
    }
}
