package com.irinthekkan.birthdayreminder

import com.irinthekkan.birthdayreminder.domain.BackupReminderPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.TimeUnit

class BackupReminderPolicyTest {

    @Test
    fun reminderIsActiveDuringSevenDayWindow() {
        val start = 1_000_000L
        val end = BackupReminderPolicy.computeWindowEnd(start)

        assertTrue(BackupReminderPolicy.isReminderActive(true, end, start))
        assertEquals(7, BackupReminderPolicy.remainingDays(true, end, start))

        val dayThree = start + TimeUnit.DAYS.toMillis(3)
        assertTrue(BackupReminderPolicy.isReminderActive(true, end, dayThree))
        assertEquals(4, BackupReminderPolicy.remainingDays(true, end, dayThree))
    }

    @Test
    fun reminderStopsStrictlyAfterSevenDays() {
        val start = 1_000_000L
        val end = BackupReminderPolicy.computeWindowEnd(start)

        assertFalse(BackupReminderPolicy.isReminderActive(true, end, end))
        assertEquals(0, BackupReminderPolicy.remainingDays(true, end, end))

        val dayEight = start + TimeUnit.DAYS.toMillis(8)
        assertFalse(BackupReminderPolicy.isReminderActive(true, end, dayEight))
        assertEquals(0, BackupReminderPolicy.remainingDays(true, end, dayEight))
    }

    @Test
    fun reminderStopsImmediatelyWhenBackedUp() {
        val start = 1_000_000L
        val end = BackupReminderPolicy.computeWindowEnd(start)
        val oneHourLater = start + TimeUnit.HOURS.toMillis(1)

        assertFalse(BackupReminderPolicy.isReminderActive(false, end, oneHourLater))
        assertEquals(0, BackupReminderPolicy.remainingDays(false, end, oneHourLater))
    }
}
