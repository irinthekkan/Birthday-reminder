package com.irinthekkan.birthdayreminder.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.irinthekkan.birthdayreminder.data.local.AppDatabase
import com.irinthekkan.birthdayreminder.data.local.BackupPreferences
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class EventReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        val daysBefore = intent.getIntExtra(EXTRA_DAYS_BEFORE, 0)
        if (eventId <= 0L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = BackupPreferences(context)
                val state = prefs.getState()
                if (!state.notificationsEnabled) return@launch

                val event = AppDatabase.getInstance(context).specialEventDao().getEventById(eventId)
                    ?: return@launch

                val nextDate = DateCalculator.nextOccurrence(event)
                val countLabel = DateCalculator.formatCountLabel(event, nextDate.year)
                val whenLabel = when (daysBefore) {
                    0 -> "Today"
                    1 -> "Tomorrow"
                    else -> "In $daysBefore days"
                }

                val title = buildString {
                    append(event.name)
                    append(" • ")
                    append(event.eventType.displayName)
                }
                val body = buildString {
                    append(whenLabel)
                    if (countLabel != null) {
                        append(" — ")
                        append(countLabel)
                    }
                    if (event.notes.isNotBlank()) {
                        append("\n")
                        append(event.notes)
                    }
                }

                val notifId = ((eventId * 31L) + daysBefore).toInt()
                NotificationHelper.showEventNotification(context, notifId, title, body)

                // Reschedule for next year's occurrence.
                ReminderScheduler.scheduleEventReminder(context, event, daysBefore)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_DAYS_BEFORE = "extra_days_before"
    }
}
