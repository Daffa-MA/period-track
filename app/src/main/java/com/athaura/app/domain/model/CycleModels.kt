package com.athaura.app.domain.model

import com.athaura.app.domain.usecase.PhaseInfo
import java.time.LocalDate

data class CycleData(
    val lastPeriodStartDate: LocalDate?,
    val averageCycleLength: Int,
    val periodDuration: Int
)

data class CycleState(
    val currentCycleDay: Int,
    val phase: PhaseInfo,
    val nextPeriodDate: LocalDate,
    /** The length the prediction was actually computed with, so the copy never contradicts it. */
    val cycleLength: Int,
    val cycleProgress: Float, // 0-1
    val ovulationDate: LocalDate?,
    val fertileWindowStart: LocalDate?,
    val fertileWindowEnd: LocalDate?
) {
    val cyclePhaseName: String get() = phase.label
}

data class DailyTracking(
    val date: LocalDate,
    val mood: String?,
    val symptoms: List<String>,
    val menstrualFlow: String?,
    val painIntensity: Int?,
    val energyLevel: Int?,
    val notes: String?
)
