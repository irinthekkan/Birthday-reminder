package com.irinthekkan.birthdayreminder

import com.irinthekkan.birthdayreminder.data.model.EventType
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class DateCalculatorTest {

    @Test
    fun feb29ResolvesToFeb28InNonLeapYear() {
        val date = DateCalculator.resolveDateInYear(day = 29, month = 2, targetYear = 2025)
        assertEquals(LocalDate.of(2025, 2, 28), date)
    }

    @Test
    fun feb29ResolvesToFeb29InLeapYear() {
        val date = DateCalculator.resolveDateInYear(day = 29, month = 2, targetYear = 2024)
        assertEquals(LocalDate.of(2024, 2, 29), date)
    }

    @Test
    fun nextOccurrenceAdvancesToNextYearIfPast() {
        val event = SpecialEvent(name = "Alex", day = 10, month = 3)
        val next = DateCalculator.nextOccurrence(event, fromDate = LocalDate.of(2026, 6, 1))
        assertEquals(LocalDate.of(2027, 3, 10), next)
    }

    @Test
    fun nextOccurrenceReturnsTodayWhenMatching() {
        val event = SpecialEvent(name = "Alex", day = 14, month = 5)
        val today = LocalDate.of(2026, 5, 14)
        assertEquals(today, DateCalculator.nextOccurrence(event, today))
        assertEquals(0L, DateCalculator.daysUntil(event, today))
    }

    @Test
    fun ageAndAnniversaryLabelsFormatCorrectly() {
        val birthday = SpecialEvent(type = EventType.BIRTHDAY.name, name = "Sam", day = 1, month = 1, year = 1996)
        assertEquals("Turns 30", DateCalculator.formatCountLabel(birthday, 2026))

        val anniversary = SpecialEvent(type = EventType.ANNIVERSARY.name, name = "Wedding", day = 1, month = 1, year = 2021)
        assertEquals("5th Anniversary", DateCalculator.formatCountLabel(anniversary, 2026))

        val hidden = birthday.copy(showCount = false)
        assertNull(DateCalculator.formatCountLabel(hidden, 2026))

        val manual = SpecialEvent(type = EventType.ANNIVERSARY.name, name = "Ring", day = 2, month = 2, year = null, manualCount = 21)
        assertEquals("21st Anniversary", DateCalculator.formatCountLabel(manual, 2026))
    }

    @Test
    fun dayMonthValidationAllowsFeb29AndRejectsInvalidDates() {
        assertTrue(DateCalculator.isValidDayMonth(29, 2))
        assertFalse(DateCalculator.isValidDayMonth(30, 2))
        assertFalse(DateCalculator.isValidDayMonth(31, 4))
        assertFalse(DateCalculator.isValidDayMonth(1, 13))
    }
}
