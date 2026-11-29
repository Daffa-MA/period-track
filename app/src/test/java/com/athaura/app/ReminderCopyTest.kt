package com.athaura.app

import com.athaura.app.data.reminders.ReminderCopy
import com.athaura.app.domain.model.CycleData
import com.athaura.app.domain.usecase.CyclePhase
import com.athaura.app.domain.usecase.CycleStateCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * Reminder text is the only thing most users will read before opening the app, so it has to follow
 * the cycle rather than repeat one generic line every day.
 */
class ReminderCopyTest {

    private val baseline = LocalDate.of(2026, 11, 19)
    private fun stateOn(today: LocalDate) = CycleStateCalculator.calculate(
        CycleData(lastPeriodStartDate = baseline, averageCycleLength = 28, periodDuration = 5),
        today
    )

    @Test
    fun `menstrual days name the day and ask for flow`() {
        val copy = ReminderCopy.dailyLog(stateOn(baseline.plusDays(1)), discreet = false)
        assertEquals("Day 2 · period days", copy.title)
        assertTrue(copy.body.contains("flow", ignoreCase = true))
    }

    @Test
    fun `follicular copy talks about energy not flow`() {
        val copy = ReminderCopy.dailyLog(stateOn(baseline.plusDays(8)), discreet = false)
        assertTrue(copy.title.contains("follicular"))
        assertTrue(copy.body.contains("Energy", ignoreCase = true))
    }

    @Test
    fun `ovulation copy marks the fertile window as an estimate`() {
        val copy = ReminderCopy.dailyLog(stateOn(baseline.plusDays(13)), discreet = false)
        assertEquals(CyclePhase.Ovulation, stateOn(baseline.plusDays(13))!!.phase.phase)
        assertTrue(copy.title.contains("ovulation"))
        assertTrue(copy.body.contains("estimate", ignoreCase = true))
    }

    @Test
    fun `late luteal copy counts down to the period`() {
        // day 26 of a 28-day cycle: two more cycle days, so the period is three days out.
        val copy = ReminderCopy.dailyLog(stateOn(baseline.plusDays(25)), discreet = false)
        assertEquals("Period expected in 3 days", copy.title)
    }

    @Test
    fun `discreet copy never mentions a cycle word`() {
        val words = listOf("period", "cycle", "luteal", "follicular", "ovulation", "day ")
        val copy = ReminderCopy.dailyLog(stateOn(baseline.plusDays(25)), discreet = true)
        words.forEach { word ->
            assertTrue(
                "discreet copy leaked \"$word\": ${copy.title} / ${copy.body}",
                !copy.title.contains(word, true) && !copy.body.contains(word, true)
            )
        }
    }

    @Test
    fun `without a baseline the copy asks for one instead of inventing a day`() {
        val copy = ReminderCopy.dailyLog(null, discreet = false)
        assertTrue(!copy.title.contains("Day "))
        assertTrue(copy.body.contains("cycle date", ignoreCase = true))
    }

    @Test
    fun `period reminder explains the estimate came from the cycle length`() {
        val copy = ReminderCopy.periodReminder(daysBefore = 2, cycleLength = 28, discreet = false)
        assertEquals("Period expected in 2 days", copy.title)
        assertTrue(copy.body.contains("28-day"))
        assertTrue(copy.body.contains("shift", ignoreCase = true))
    }

    @Test
    fun `zero days ahead says today instead of zero days`() {
        assertEquals(
            "Your period is expected today",
            ReminderCopy.periodReminder(daysBefore = 0, cycleLength = 28, discreet = false).title
        )
        assertEquals(
            "Period expected tomorrow",
            ReminderCopy.periodReminder(daysBefore = 1, cycleLength = 28, discreet = false).title
        )
    }

    @Test
    fun `one day before reads as singular`() {
        val copy = ReminderCopy.periodReminder(daysBefore = 1, cycleLength = 30, discreet = false)
        assertEquals("Period expected tomorrow", copy.title)
    }
}
