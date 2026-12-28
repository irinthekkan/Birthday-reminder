package com.irinthekkan.birthdayreminder.domain

import java.util.concurrent.TimeUnit
import kotlin.math.ceil

/**
 * Pure policy implementing the 7-day backup reminder window.
 * Reminders fire only during the 7 days following a newly added entry
 * and stop immediately once a backup completes or after day 7 expires.
 */
object BackupReminderPolicy {
    const val REMINDER_WINDOW_DAYS: Long = 7L
    val REMINDER_WINDOW_MILLIS: Long = TimeUnit.DAYS.toMillis(REMINDER_WINDOW_DAYS)

    fun computeWindowEnd(startTimeMillis: Long): Long {
        return startTimeMillis + REMINDER_WINDOW_MILLIS
    }

    fun isReminderActive(
        hasUnbackedUpChanges: Boolean,
        windowExpiresAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        return hasUnbackedUpChanges &&
            windowExpiresAtMillis > 0L &&
            nowMillis < windowExpiresAtMillis
    }

    fun remainingDays(
        hasUnbackedUpChanges: Boolean,
        windowExpiresAtMillis: Long,
        nowMillis: Long
    ): Int {
        if (!isReminderActive(hasUnbackedUpChanges, windowExpiresAtMillis, nowMillis)) return 0
        val remainingMillis = windowExpiresAtMillis - nowMillis
        val days = ceil(remainingMillis.toDouble() / TimeUnit.DAYS.toMillis(1).toDouble()).toInt()
        return days.coerceIn(1, REMINDER_WINDOW_DAYS.toInt())
    }
}
