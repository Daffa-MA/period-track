package com.athaura.app

import com.athaura.app.domain.model.CycleData
import com.athaura.app.domain.usecase.CycleStateCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class CycleStateCalculatorTest {

    private fun data(baseline: LocalDate?) = CycleData(
        lastPeriodStartDate = baseline,
        averageCycleLength = 28,
        periodDuration = 5
    )

    @Test
    fun `no baseline means no state at all`() {
        assertNull(CycleStateCalculator.calculate(data(null), LocalDate.of(2026, 11, 23)))
    }

    @Test
    fun `cycle day counts from the baseline`() {
        val state = CycleStateCalculator.calculate(
            data(LocalDate.of(2026, 11, 19)),
            LocalDate.of(2026, 11, 23)
        )!!
        assertEquals(5, state.currentCycleDay)
    }

    @Test
    fun `next period is one full cycle after the baseline`() {
        val state = CycleStateCalculator.calculate(
            data(LocalDate.of(2026, 11, 19)),
            LocalDate.of(2026, 11, 23)
        )!!
        assertEquals(LocalDate.of(2026, 12, 17), state.nextPeriodDate)
    }

    @Test
    fun `next period rolls forward when the baseline is old`() {
        val state = CycleStateCalculator.calculate(
            data(LocalDate.of(2026, 9, 1)),
            LocalDate.of(2026, 11, 23)
        )!!
        // 1 Sep + 28*3 = 24 Nov, the next cycle after today.
        assertEquals(LocalDate.of(2026, 11, 24), state.nextPeriodDate)
    }

    @Test
    fun `next period is never in the past`() {
        val state = CycleStateCalculator.calculate(
            data(LocalDate.of(2026, 1, 1)),
            LocalDate.of(2026, 11, 23)
        )!!
        assert(state.nextPeriodDate.isAfter(LocalDate.of(2026, 11, 23)))
    }

    @Test
    fun `a baseline in the future never produces a negative cycle day`() {
        val today = LocalDate.of(2026, 11, 23)
        val state = CycleStateCalculator.calculate(
            data(LocalDate.of(2026, 12, 5)),
            today
        )!!
        assert(state.currentCycleDay >= 1) { "cycle day was ${state.currentCycleDay}" }
        assertEquals(1, state.currentCycleDay)
    }

    @Test
    fun `a broken cycle length cannot crash the calculator`() {
        val broken = CycleData(
            lastPeriodStartDate = LocalDate.of(2026, 11, 19),
            averageCycleLength = 0,
            periodDuration = 5
        )
        val state = CycleStateCalculator.calculate(broken, LocalDate.of(2026, 11, 23))!!
        assert(state.currentCycleDay >= 1)
        assert(state.nextPeriodDate.isAfter(LocalDate.of(2026, 11, 23)))
    }

    @Test
    fun `a very old baseline still reports a next period in the future`() {
        // 40-day cycles over 3 years is more than the old 24-cycle loop could reach.
        val old = CycleData(
            lastPeriodStartDate = LocalDate.of(2023, 1, 1),
            averageCycleLength = 40,
            periodDuration = 5
        )
        val today = LocalDate.of(2026, 11, 23)
        val state = CycleStateCalculator.calculate(old, today)!!
        assert(state.nextPeriodDate.isAfter(today)) { "got ${state.nextPeriodDate}" }
    }

    @Test
    fun `the reported length is the one the prediction used`() {
        val today = LocalDate.of(2026, 11, 26)
        listOf(1, 5, 13, 24, 28).forEach { day ->
            val state = CycleStateCalculator.calculate(
                data(LocalDate.of(2026, 11, 26).minusDays((day - 1).toLong())),
                today
            )!!
            assertEquals(day, state.currentCycleDay)
            // The old copy divided the day back out of a rounded float and printed 27 for a
            // 28-day cycle, contradicting the next-period date on the same card.
            assertEquals("cycle day $day", 28, state.cycleLength)
        }
    }
}
