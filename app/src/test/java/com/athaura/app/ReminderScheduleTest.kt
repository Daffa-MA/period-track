package com.athaura.app

import com.athaura.app.data.reminders.ReminderSchedule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class ReminderScheduleTest {

    @Test
    fun `daily delay is the time left until the chosen hour`() {
        val now = LocalDateTime.of(2026, 11, 23, 9, 0)
        val delay = ReminderSchedule.delayUntilNext(now, hour = 20, minute = 0)
        assertEquals(11 * 60 * 60 * 1000L, delay)
    }

    @Test
    fun `daily delay at the exact time rolls to tomorrow`() {
        val now = LocalDateTime.of(2026, 11, 23, 20, 0)
        val delay = ReminderSchedule.delayUntilNext(now, hour = 20, minute = 0)
        assertEquals(24 * 60 * 60 * 1000L, delay)
    }

    @Test
    fun `daily delay is never zero or negative`() {
        val now = LocalDateTime.of(2026, 11, 23, 20, 0, 30)
        val delay = ReminderSchedule.delayUntilNext(now, hour = 20, minute = 0)
        assertTrue(delay > 0)
    }

    @Test
    fun `period reminder returns the next predicted period`() {
        val today = LocalDate.of(2026, 11, 23)
        val date = ReminderSchedule.periodReminderDate(
            lastPeriodStart = LocalDate.of(2026, 11, 19),
            cycleLength = 28,
            daysBefore = 2,
            today = today
        )
        assertEquals(LocalDate.of(2026, 12, 17), date)
    }

    @Test
    fun `the predicted day itself is not skipped`() {
        // A predicted date of "today" used to be stepped a whole cycle ahead, so the day-of notice
        // could never fire.
        val today = LocalDate.of(2026, 12, 17)
        val date = ReminderSchedule.periodReminderDate(
            lastPeriodStart = today.minusDays(28),
            cycleLength = 28,
            daysBefore = 2,
            today = today
        )
        assertEquals(today, date)
        assertTrue(ReminderSchedule.shouldNotifyPeriod(today, date!!, 2))
    }

    @Test
    fun `period reminder skips cycles that have already passed`() {
        val today = LocalDate.of(2027, 1, 5)
        val date = ReminderSchedule.periodReminderDate(
            lastPeriodStart = LocalDate.of(2026, 11, 19),
            cycleLength = 28,
            daysBefore = 2,
            today = today
        )
        assertEquals(LocalDate.of(2027, 1, 14), date)
    }

    @Test
    fun `daily nudge stays quiet when the day is already logged`() {
        assertFalse(ReminderSchedule.shouldRemindDaily(enabled = true, loggedToday = true))
        assertTrue(ReminderSchedule.shouldRemindDaily(enabled = true, loggedToday = false))
        assertFalse(ReminderSchedule.shouldRemindDaily(enabled = false, loggedToday = false))
    }

    @Test
    fun `period reminder fires on the heads-up day and on the predicted day`() {
        val predicted = LocalDate.of(2026, 12, 17)
        // Two notices per cycle, not one per morning of the window.
        assertFalse(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 14), predicted, 2))
        assertTrue(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 15), predicted, 2))
        assertFalse(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 16), predicted, 2))
        assertTrue(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 17), predicted, 2))
        assertFalse(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 18), predicted, 2))
    }

    @Test
    fun `a zero day setting collapses to the predicted day only`() {
        val predicted = LocalDate.of(2026, 12, 17)
        assertFalse(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 16), predicted, 0))
        assertTrue(ReminderSchedule.shouldNotifyPeriod(LocalDate.of(2026, 12, 17), predicted, 0))
    }

    @Test
    fun `period reminder needs a baseline`() {
        assertNull(
            ReminderSchedule.periodReminderDate(
                lastPeriodStart = null,
                cycleLength = 28,
                daysBefore = 2,
                today = LocalDate.of(2026, 11, 23)
            )
        )
    }
}
