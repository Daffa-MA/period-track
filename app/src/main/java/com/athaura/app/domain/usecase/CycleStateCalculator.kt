package com.athaura.app.domain.usecase

import com.athaura.app.domain.model.CycleData
import com.athaura.app.domain.model.CycleState
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Derives the current cycle state from what the user entered.
 * Returns null when there is no last-period date, because a cycle day cannot be invented.
 */
object CycleStateCalculator {

    /** Anything outside this range is a corrupt preference value, not a real cycle. */
    private const val MIN_CYCLE_LENGTH = 10
    private const val MAX_CYCLE_LENGTH = 120

    fun calculate(cycleData: CycleData, today: LocalDate = LocalDate.now()): CycleState? {
        val baseline = cycleData.lastPeriodStartDate ?: return null
        // A stored 0 divided by zero and took the whole Today screen down with it.
        val cycleLength = cycleData.averageCycleLength.coerceIn(MIN_CYCLE_LENGTH, MAX_CYCLE_LENGTH)
        // A first day in the future means the cycle has not begun: day 1 is the honest answer,
        // and it keeps a negative day off the ring.
        val daysSinceLastPeriod = ChronoUnit.DAYS.between(baseline, today).toInt().coerceAtLeast(0)

        val currentCycleDay = (daysSinceLastPeriod % cycleLength) + 1
        val cycleProgress = currentCycleDay.toFloat() / cycleLength

        // Next period is the first cycle boundary after today (not baseline + remaining days,
        // which counted the elapsed days twice and reported it days early). Arithmetic instead of
        // a capped loop: with long cycles and a years-old baseline the loop gave up while the date
        // was still in the past.
        val cyclesNeeded = (daysSinceLastPeriod / cycleLength + 1).toLong()
        val nextPeriodDate = baseline.plusDays(cyclesNeeded * cycleLength)

        val ovulationDay = CyclePhaseCalculator.ovulationDay(cycleLength)
        val ovulationDate = if (currentCycleDay <= ovulationDay) {
            today.plusDays((ovulationDay - currentCycleDay).toLong())
        } else {
            today.plusDays((cycleLength - currentCycleDay + ovulationDay).toLong())
        }

        // The cycle this day belongs to, so the phase can report the date it ends.
        val cyclesElapsed = daysSinceLastPeriod / cycleLength
        val cycleStart = baseline.plusDays(cyclesElapsed.toLong() * cycleLength)
        val phase = CyclePhaseCalculator.forDay(
            cycleDay = currentCycleDay,
            cycleLength = cycleLength,
            periodDuration = cycleData.periodDuration,
            cycleStartDate = cycleStart
        )

        return CycleState(
            currentCycleDay = currentCycleDay,
            phase = phase,
            nextPeriodDate = nextPeriodDate,
            cycleLength = cycleLength,
            cycleProgress = cycleProgress,
            ovulationDate = ovulationDate,
            fertileWindowStart = ovulationDate.minusDays(5),
            fertileWindowEnd = ovulationDate.plusDays(1)
        )
    }
}
