package com.irinthekkan.birthdayreminder.domain

import com.irinthekkan.birthdayreminder.data.model.EventType
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import java.time.LocalDate
import java.time.Month
import java.time.Year
import java.time.temporal.ChronoUnit

object DateCalculator {

    /**
     * Resolves the calendar date for a given day/month in [targetYear].
     * Leap day (Feb 29) falls back to Feb 28 in non-leap years.
     */
    fun resolveDateInYear(day: Int, month: Int, targetYear: Int): LocalDate {
        val safeMonth = month.coerceIn(1, 12)
        val maxDay = Month.of(safeMonth).length(Year.isLeap(targetYear.toLong()))
        val safeDay = day.coerceIn(1, maxDay)
        return LocalDate.of(targetYear, safeMonth, safeDay)
    }

    /**
     * Returns whether [event] occurs on [date] (including Feb 29 -> Feb 28 in non-leap years).
     */
    fun occursOn(event: SpecialEvent, date: LocalDate): Boolean {
        val resolved = resolveDateInYear(event.day, event.month, date.year)
        return resolved == date
    }

    /**
     * Returns the next occurrence date on or after [fromDate].
     */
    fun nextOccurrence(event: SpecialEvent, fromDate: LocalDate = LocalDate.now()): LocalDate {
        val thisYearDate = resolveDateInYear(event.day, event.month, fromDate.year)
        return if (!thisYearDate.isBefore(fromDate)) {
            thisYearDate
        } else {
            resolveDateInYear(event.day, event.month, fromDate.year + 1)
        }
    }

    /**
     * Days remaining until next occurrence (0 if today).
     */
    fun daysUntil(event: SpecialEvent, fromDate: LocalDate = LocalDate.now()): Long {
        return ChronoUnit.DAYS.between(fromDate, nextOccurrence(event, fromDate))
    }

    /**
     * Returns the age / anniversary number for an event occurring in [occurrenceYear],
     * or null if unavailable or hidden.
     */
    fun computeCount(event: SpecialEvent, occurrenceYear: Int): Int? {
        if (!event.showCount) return null
        return when {
            event.year != null -> {
                val diff = occurrenceYear - event.year
                if (diff > 0) diff else null
            }
            event.manualCount != null && event.manualCount > 0 -> event.manualCount
            else -> null
        }
    }

    /**
     * Formats a concise label such as "Turns 30", "5th Anniversary", or "Year 12".
     */
    fun formatCountLabel(event: SpecialEvent, occurrenceYear: Int): String? {
        val count = computeCount(event, occurrenceYear) ?: return null
        return when (event.eventType) {
            EventType.BIRTHDAY -> "Turns $count"
            EventType.ANNIVERSARY -> "${ordinal(count)} Anniversary"
            EventType.SPECIAL_DATE -> "${ordinal(count)} Year"
        }
    }

    fun formatCountdown(days: Long): String {
        return when (days) {
            0L -> "Today"
            1L -> "Tomorrow"
            else -> "In $days days"
        }
    }

    fun formatDayMonth(day: Int, month: Int): String {
        val monthName = Month.of(month.coerceIn(1, 12)).name.lowercase()
            .replaceFirstChar { it.uppercase() }
            .take(3)
        return "$monthName $day"
    }

    fun isValidDayMonth(day: Int, month: Int): Boolean {
        if (month !in 1..12) return false
        val maxDay = Month.of(month).length(true) // Allow Feb 29
        return day in 1..maxDay
    }

    fun maxDaysInMonth(month: Int): Int {
        return Month.of(month.coerceIn(1, 12)).length(true) // Always allow up to 29 for Feb
    }

    fun ordinal(number: Int): String {
        val mod100 = number % 100
        if (mod100 in 11..13) return "${number}th"
        return when (number % 10) {
            1 -> "${number}st"
            2 -> "${number}nd"
            3 -> "${number}rd"
            else -> "${number}th"
        }
    }
}
