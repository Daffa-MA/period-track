package com.athaura.app

import com.athaura.app.domain.usecase.CalendarCalculator
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalendarCalculatorTest {

    private val calculator = CalendarCalculator()
    private val month = YearMonth.of(2026, 11)

    @Test
    fun `without a baseline nothing is predicted`() {
        val days = calculator.generateMonth(
            yearMonth = month,
            lastPeriodStart = null,
            cycleLength = 28,
            periodDuration = 5
        )
        assertFalse(days.any { it.isPredictedPeriodDay })
        assertFalse(days.any { it.isOvulationDay })
        assertFalse(days.any { it.isFertileDay })
        assertFalse(days.any { it.isPeriodDay })
    }

    @Test
    fun `logged days still show without a baseline`() {
        val logged = LocalDate.of(2026, 11, 20)
        val period = LocalDate.of(2026, 11, 21)
        val days = calculator.generateMonth(
            yearMonth = month,
            lastPeriodStart = null,
            cycleLength = 28,
            periodDuration = 5,
            trackedDates = setOf(logged),
            loggedPeriodDates = setOf(period)
        )
        assertTrue(days.first { it.date == logged }.hasTracking)
        assertTrue(days.first { it.date == period }.isPeriodDay)
    }

    @Test
    fun `with a baseline the period window is predicted`() {
        val days = calculator.generateMonth(
            yearMonth = month,
            lastPeriodStart = LocalDate.of(2026, 11, 19),
            cycleLength = 28,
            periodDuration = 5
        )
        val predicted = days.filter { it.isPredictedPeriodDay }.map { it.date }
        assertTrue(predicted.contains(LocalDate.of(2026, 11, 19)))
        assertTrue(predicted.contains(LocalDate.of(2026, 11, 23)))
        assertFalse(predicted.contains(LocalDate.of(2026, 11, 24)))
    }

    @Test
    fun `ovulation and fertile days only appear with a baseline`() {
        val november = calculator.generateMonth(
            yearMonth = month,
            lastPeriodStart = LocalDate.of(2026, 11, 19),
            cycleLength = 28,
            periodDuration = 5
        )
        assertTrue(november.any { it.isFertileDay })

        // Cycle day 14 falls on 1 Dec for this baseline, so ovulation lands in December.
        val december = calculator.generateMonth(
            yearMonth = YearMonth.of(2026, 12),
            lastPeriodStart = LocalDate.of(2026, 11, 19),
            cycleLength = 28,
            periodDuration = 5
        )
        assertTrue(december.any { it.isOvulationDay })
    }
}
