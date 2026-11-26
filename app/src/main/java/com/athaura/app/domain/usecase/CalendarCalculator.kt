package com.athaura.app.domain.usecase

import java.time.LocalDate
import java.time.YearMonth

data class CalendarDayState(
    val date: LocalDate,
    val dayOfMonth: Int,
    val isPeriodDay: Boolean = false,
    val isPredictedPeriodDay: Boolean = false,
    val isOvulationDay: Boolean = false,
    val isFertileDay: Boolean = false,
    val isToday: Boolean = false,
    val hasTracking: Boolean = false
)

class CalendarCalculator {
    fun generateMonth(
        yearMonth: YearMonth,
        lastPeriodStart: LocalDate?,
        cycleLength: Int,
        periodDuration: Int,
        trackedDates: Set<LocalDate> = emptySet(),
        loggedPeriodDates: Set<LocalDate> = emptySet()
    ): List<CalendarDayState> {
        val days = mutableListOf<CalendarDayState>()
        val today = LocalDate.now()
        val firstDay = yearMonth.atDay(1)
        val lastDay = yearMonth.atEndOfMonth()

        // Add leading empty days
        val firstWeekday = firstDay.dayOfWeek.value % 7 // 0 = Sunday
        for (i in 0 until firstWeekday) {
            days.add(CalendarDayState(
                date = firstDay.minusDays((firstWeekday - i).toLong()),
                dayOfMonth = 0,
                isPeriodDay = false
            ))
        }

        // Add month days
        var currentDate = firstDay
        while (currentDate <= lastDay) {
            // Without a start date there is no cycle day, so nothing is predicted.
            val cycleDay = lastPeriodStart?.let {
                val daysFromLastPeriod = java.time.temporal.ChronoUnit.DAYS.between(it, currentDate).toInt()
                (daysFromLastPeriod % cycleLength) + 1
            }
            val inPeriodWindow = cycleDay != null && cycleDay in 1..periodDuration
            // Solid fill only when the user really logged a flow; the rest is an estimate
            // derived from the cycle baseline, so it must look predicted.
            val isPeriod = currentDate in loggedPeriodDates
            val isPredictedPeriod = inPeriodWindow && !isPeriod

            val ovulationDay = CyclePhaseCalculator.ovulationDay(cycleLength)
            val isOvulation = cycleDay != null && cycleDay == ovulationDay
            val isFertile = cycleDay != null && cycleDay in (ovulationDay - 5)..(ovulationDay + 1)

            days.add(CalendarDayState(
                date = currentDate,
                dayOfMonth = currentDate.dayOfMonth,
                isPeriodDay = isPeriod,
                isPredictedPeriodDay = isPredictedPeriod,
                isOvulationDay = isOvulation,
                isFertileDay = isFertile && !isOvulation && !isPeriod,
                isToday = currentDate == today,
                hasTracking = currentDate in trackedDates
            ))

            currentDate = currentDate.plusDays(1)
        }

        return days
    }

    fun getPreviousMonth(yearMonth: YearMonth): YearMonth = yearMonth.minusMonths(1)
    fun getNextMonth(yearMonth: YearMonth): YearMonth = yearMonth.plusMonths(1)
}
