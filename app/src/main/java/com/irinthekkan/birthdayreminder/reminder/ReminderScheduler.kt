package com.irinthekkan.birthdayreminder.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.irinthekkan.birthdayreminder.data.model.SpecialEvent
import com.irinthekkan.birthdayreminder.domain.DateCalculator
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val BACKUP_WORK_NAME = "seven_day_backup_reminder"
    private val KNOWN_OFFSETS = listOf(0, 1, 2, 3, 5, 7, 14, 30)

    fun scheduleEvent(context: Context, event: SpecialEvent) {
        cancelEvent(context, event.id)
        event.reminderDaysBefore.forEach { daysBefore ->
            scheduleEventReminder(context, event, daysBefore)
        }
    }

    fun scheduleEventReminder(context: Context, event: SpecialEvent, daysBefore: Int) {
        if (event.id <= 0L) return
        val triggerTimeMillis = computeNextTriggerMillis(event, daysBefore) ?: return

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = buildEventPendingIntent(context, event.id, daysBefore)

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                } else {
                    alarmManager.setAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        triggerTimeMillis,
                        pendingIntent
                    )
                }
            } else {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerTimeMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerTimeMillis,
                pendingIntent
            )
        }
    }

    fun cancelEvent(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        KNOWN_OFFSETS.forEach { offset ->
            val pendingIntent = buildEventPendingIntent(context, eventId, offset)
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun rescheduleAllEvents(context: Context, events: List<SpecialEvent>) {
        events.forEach { scheduleEvent(context, it) }
    }

    fun cancelAllEvents(context: Context, events: List<SpecialEvent>) {
        events.forEach { cancelEvent(context, it.id) }
    }

    /**
     * Schedules a daily WorkManager check that notifies once per day strictly during the 7-day window.
     */
    fun scheduleDailyBackupReminder(context: Context, hour: Int, minute: Int) {
        val initialDelayMinutes = computeInitialDelayMinutes(hour, minute)
        val request = PeriodicWorkRequestBuilder<BackupReminderWorker>(1, TimeUnit.DAYS)
            .setInitialDelay(initialDelayMinutes, TimeUnit.MINUTES)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            BACKUP_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelBackupReminder(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(BACKUP_WORK_NAME)
        NotificationHelper.cancelBackupNotification(context)
    }

    private fun computeNextTriggerMillis(event: SpecialEvent, daysBefore: Int): Long? {
        val zone = ZoneId.systemDefault()
        val now = LocalDateTime.now(zone)
        val today = now.toLocalDate()
        val reminderTime = LocalTime.of(
            event.reminderHour.coerceIn(0, 23),
            event.reminderMinute.coerceIn(0, 59)
        )

        var candidateYear = today.year
        repeat(3) {
            val eventDate = DateCalculator.resolveDateInYear(event.day, event.month, candidateYear)
            val triggerDateTime = LocalDateTime.of(eventDate.minusDays(daysBefore.toLong()), reminderTime)
            if (triggerDateTime.isAfter(now)) {
                return triggerDateTime.atZone(zone).toInstant().toEpochMilli()
            }
            candidateYear += 1
        }
        return null
    }

    private fun computeInitialDelayMinutes(hour: Int, minute: Int): Long {
        val now = LocalDateTime.now()
        val targetTime = LocalTime.of(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
        var target = LocalDateTime.of(LocalDate.now(), targetTime)
        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }
        val minutes = Duration.between(now, target).toMinutes()
        return minutes.coerceAtLeast(15L)
    }

    private fun buildEventPendingIntent(
        context: Context,
        eventId: Long,
        daysBefore: Int
    ): PendingIntent {
        val requestCode = ((eventId * 100L) + daysBefore).toInt()
        val intent = Intent(context, EventReminderReceiver::class.java).apply {
            putExtra(EventReminderReceiver.EXTRA_EVENT_ID, eventId)
            putExtra(EventReminderReceiver.EXTRA_DAYS_BEFORE, daysBefore)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
