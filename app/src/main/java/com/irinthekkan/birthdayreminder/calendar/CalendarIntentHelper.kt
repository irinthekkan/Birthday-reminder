package com.irinthekkan.birthdayreminder.calendar

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import java.time.ZoneOffset

object CalendarIntentHelper {

    /**
     * Opens the device's default calendar app pre-filled with a yearly recurring all-day event.
     * Requires zero calendar permissions.
     */
    fun openAddToCalendar(context: Context, event: SpecialEvent): Boolean {
        val nextDate = DateCalculator.nextOccurrence(event)
        val startMillis = nextDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        val endMillis = nextDate.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

        val countLabel = DateCalculator.formatCountLabel(event, nextDate.year)
        val title = buildString {
            append(event.name)
            append(" — ")
            append(event.eventType.displayName)
            if (countLabel != null) {
                append(" (")
                append(countLabel)
                append(")")
            }
        }

        val description = buildString {
            if (event.year != null) {
                append("Original year: ${event.year}")
            } else if (event.manualCount != null && event.showCount) {
                append("Count: ${event.manualCount}")
            }
            if (event.notes.isNotBlank()) {
                if (isNotEmpty()) append("\n")
                append(event.notes)
            }
        }

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, true)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endMillis)
            putExtra(CalendarContract.Events.RRULE, "FREQ=YEARLY")
            putExtra(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_FREE)
            if (description.isNotBlank()) {
                putExtra(CalendarContract.Events.DESCRIPTION, description)
            }
        }

        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }
}
