package com.athaura.app.data.dummy

import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.domain.model.CycleData
import com.athaura.app.domain.model.CycleState
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.domain.usecase.CyclePhaseCalculator
import java.time.LocalDate

object DummyCycleCalculator {
    fun calculateCycleState(cycleData: CycleData): CycleState {
        val today = LocalDate.now()
        val daysSinceLastPeriod = java.time.temporal.ChronoUnit.DAYS.between(
            cycleData.lastPeriodStartDate,
            today
        ).toInt()

        val currentCycleDay = (daysSinceLastPeriod % cycleData.averageCycleLength) + 1
        val cycleProgress = currentCycleDay.toFloat() / cycleData.averageCycleLength

        val nextPeriodDate = cycleData.lastPeriodStartDate.plusDays(
            (cycleData.averageCycleLength - daysSinceLastPeriod).toLong()
        )

        val ovulationDay = CyclePhaseCalculator.ovulationDay(cycleData.averageCycleLength)
        val ovulationDate = if (currentCycleDay <= ovulationDay) {
            today.plusDays((ovulationDay - currentCycleDay).toLong())
        } else {
            today.plusDays((cycleData.averageCycleLength - currentCycleDay + ovulationDay).toLong())
        }

        val fertilityStart = ovulationDate.minusDays(5)
        val fertilityEnd = ovulationDate.plusDays(1)

        // The cycle this day belongs to, so the phase can report the date it ends.
        val cyclesElapsed = daysSinceLastPeriod / cycleData.averageCycleLength
        val cycleStart = cycleData.lastPeriodStartDate.plusDays(
            (cyclesElapsed.toLong() * cycleData.averageCycleLength)
        )
        val phase = CyclePhaseCalculator.forDay(
            cycleDay = currentCycleDay,
            cycleLength = cycleData.averageCycleLength,
            periodDuration = cycleData.periodDuration,
            cycleStartDate = cycleStart
        )

        return CycleState(
            currentCycleDay = currentCycleDay,
            phase = phase,
            nextPeriodDate = nextPeriodDate,
            cycleProgress = cycleProgress,
            ovulationDate = ovulationDate,
            fertileWindowStart = fertilityStart,
            fertileWindowEnd = fertilityEnd
        )
    }
}

object DummyTrackingRepository {
    fun getTodayTracking(): DailyTracking? {
        return DailyTracking(
            date = LocalDate.now(),
            mood = null,
            symptoms = emptyList(),
            menstrualFlow = null,
            painIntensity = null,
            energyLevel = null,
            notes = null
        )
    }

    fun getTrackingTip(): String {
        val tips = listOf(
            "Stay hydrated throughout the day",
            "Regular exercise can help ease symptoms",
            "Track your mood to spot patterns",
            "Get enough sleep for better health",
            "Manage stress with meditation or yoga"
        )
        return tips.random()
    }
}

object DummyCycleRepository {
    /** Cycle baseline now comes from what the user set in Settings. */
    fun getCycleData(): CycleData {
        val profile = LocalProfileStore.profile.value
        return CycleData(
            lastPeriodStartDate = profile.lastPeriodStart ?: LocalDate.now().minusDays(10),
            averageCycleLength = profile.cycleLength,
            periodDuration = profile.periodDuration
        )
    }
}
