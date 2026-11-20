package com.athaura.app

import com.athaura.app.domain.usecase.CyclePhase
import com.athaura.app.domain.usecase.CyclePhaseCalculator
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CyclePhaseCalculatorTest {

    @Test
    fun ovulationSitsFourteenDaysBeforeNextPeriod() {
        assertEquals(14, CyclePhaseCalculator.ovulationDay(28))
        assertEquals(7, CyclePhaseCalculator.ovulationDay(21))
        assertEquals(21, CyclePhaseCalculator.ovulationDay(35))
    }

    @Test
    fun phasesCoverEveryCycleDayWithoutOverlap() {
        for (length in listOf(21, 24, 28, 33, 40)) {
            for (period in listOf(3, 5, 7)) {
                val days = CyclePhaseCalculator.ranges(length, period)
                    .flatMap { (phase, range) -> range.map { it to phase } }
                val cycleDays = days.map { it.first }

                assertEquals("cycle $length / period $period", length, cycleDays.size)
                assertEquals("cycle $length / period $period", (1..length).toList(), cycleDays)
                assertTrue(
                    "unordered days for $length / $period",
                    cycleDays.zipWithNext().all { (a, b) -> b == a + 1 }
                )
            }
        }
    }

    @Test
    fun firstAndLastCycleDayLandInTheExpectedPhase() {
        val start = LocalDate.of(2026, 3, 1)
        val first = CyclePhaseCalculator.forDay(1, 28, 5, start)
        assertEquals(CyclePhase.Menstrual, first.phase)
        assertEquals(1, first.dayInPhase)
        assertEquals(5, first.totalDays)
        assertEquals(LocalDate.of(2026, 3, 5), first.endsOn)

        val last = CyclePhaseCalculator.forDay(28, 28, 5, start)
        assertEquals(CyclePhase.Luteal, last.phase)
        assertEquals(13, last.totalDays)
        assertEquals(LocalDate.of(2026, 3, 28), last.endsOn)
        assertEquals(0, last.daysLeft)
    }

    @Test
    fun ovulationDayIsTheSecondDayOfTheOvulationPhase() {
        val start = LocalDate.of(2026, 3, 1)
        val info = CyclePhaseCalculator.forDay(14, 28, 5, start)
        assertEquals(CyclePhase.Ovulation, info.phase)
        assertEquals(2, info.dayInPhase)
        assertEquals(3, info.totalDays)
        assertEquals(LocalDate.of(2026, 3, 15), info.endsOn)
    }

    @Test
    fun shortCycleStillProducesOrderedPhases() {
        val days = CyclePhaseCalculator.ranges(21, 7).flatMap { it.second.toList() }
        assertEquals((1..21).toList(), days)
        assertFalse(days.isEmpty())
    }

    @Test
    fun phaseProgressStaysWithinZeroAndOne() {
        val start = LocalDate.now()
        for (day in 1..28) {
            val info = CyclePhaseCalculator.forDay(day, 28, 5, start)
            assertTrue("day $day", info.progress in 0f..1f)
            assertTrue("day $day", info.dayInPhase in 1..info.totalDays)
        }
    }
}
