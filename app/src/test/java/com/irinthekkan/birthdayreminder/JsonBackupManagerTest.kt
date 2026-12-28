package com.irinthekkan.birthdayreminder

import com.irinthekkan.birthdayreminder.data.backup.JsonBackupManager
import com.irinthekkan.birthdayreminder.data.model.EventType
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class JsonBackupManagerTest {

    @Test
    fun encodeDecodeRoundTripPreservesFields() {
        val original = listOf(
            SpecialEvent(
                id = 1,
                type = EventType.BIRTHDAY.name,
                name = "Maya",
                day = 14,
                month = 5,
                year = 1995,
                showCount = true,
                manualCount = null,
                reminderDaysBeforeCsv = "0,1,7",
                reminderHour = 8,
                reminderMinute = 30,
                notes = "Coffee mug"
            ),
            SpecialEvent(
                id = 2,
                type = EventType.ANNIVERSARY.name,
                name = "Wedding",
                day = 22,
                month = 11,
                year = null,
                showCount = true,
                manualCount = 5,
                reminderDaysBeforeCsv = "0,3",
                reminderHour = 9,
                reminderMinute = 0,
                notes = ""
            )
        )

        val encoded = JsonBackupManager.encode(original, Instant.parse("2026-12-28T02:00:00Z"))
        val decoded = JsonBackupManager.decode(encoded).getOrThrow()

        assertEquals(2, decoded.size)
        assertEquals("Maya", decoded[0].name)
        assertEquals(1995, decoded[0].year)
        assertEquals(listOf(0, 1, 7), decoded[0].reminderDaysBefore)
        assertEquals("Coffee mug", decoded[0].notes)

        assertEquals("Wedding", decoded[1].name)
        assertNull(decoded[1].year)
        assertEquals(5, decoded[1].manualCount)
        assertEquals(EventType.ANNIVERSARY, decoded[1].eventType)
    }

    @Test
    fun decodeRejectsMalformedJson() {
        val result = JsonBackupManager.decode("{ invalid json")
        assertTrue(result.isFailure)
    }
}
