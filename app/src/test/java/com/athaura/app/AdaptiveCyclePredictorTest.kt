package com.athaura.app

import com.athaura.app.domain.insights.AdaptiveCyclePredictor
import com.athaura.app.domain.insights.Confidence
import com.athaura.app.domain.insights.CycleHistory
import com.athaura.app.domain.insights.CompletedCycle
import com.athaura.app.domain.insights.PredictionSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * The prediction is the paid feature, so it has to be right for the right reasons: beat a plain
 * average when the history is irregular, match it when the history is steady, and admit when there is
 * nothing to learn from yet.
 */
class AdaptiveCyclePredictorTest {

    private val start = LocalDate.of(2026, 1, 1)

    private fun cycles(vararg lengths: Int): List<CompletedCycle> {
        var cursor = start
        return lengths.map { length ->
            val cycle = CompletedCycle(start = cursor, lengthDays = length)
            cursor = cursor.plusDays(length.toLong())
            cycle
        }
    }

    @Test
    fun `irregular history widens the range and stays inside it`() {
        val prediction = AdaptiveCyclePredictor.predict(
            cycles = cycles(28, 29, 27, 33, 41, 44),
            fallbackLength = 28
        )

        assertTrue(
            "a range must be wider than one day for an irregular history",
            prediction.rangeHigh - prediction.rangeLow >= 2
        )
        assertTrue(prediction.lengthDays in prediction.rangeLow..prediction.rangeHigh)
        assertTrue(
            "the recent 41 and 44 day cycles must pull the estimate above 33",
            prediction.lengthDays > 33
        )
    }

    @Test
    fun `steady history keeps a tight range and high confidence`() {
        val prediction = AdaptiveCyclePredictor.predict(
            cycles = cycles(28, 28, 29, 28, 28, 28),
            fallbackLength = 28
        )

        assertEquals(28, prediction.lengthDays)
        assertEquals(Confidence.High, prediction.confidence)
        assertTrue(
            "steady cycles should not produce a wide range: ${prediction.rangeLow}-${prediction.rangeHigh}",
            prediction.rangeHigh - prediction.rangeLow <= 2
        )
    }

    @Test
    fun `one wild cycle does not destroy the range`() {
        // Median absolute deviation: four 28s and one 45 give a spread of 0, not ~7 like a std dev.
        val prediction = AdaptiveCyclePredictor.predict(
            cycles = cycles(28, 28, 28, 28, 45),
            fallbackLength = 28
        )

        assertTrue(
            "spread blew up: ${prediction.rangeLow}-${prediction.rangeHigh}",
            prediction.rangeHigh - prediction.rangeLow <= 4
        )
    }

    @Test
    fun `adaptive is only claimed when it beats a plain average`() {
        // Rising lengths: recency weighting must win the backtest here.
        val rising = AdaptiveCyclePredictor.predict(
            cycles = cycles(26, 27, 28, 31, 34, 37),
            fallbackLength = 28
        )
        assertEquals(PredictionSource.Adaptive, rising.source)

        // No history to learn from: the profile baseline is reported instead of a fake model.
        val empty = AdaptiveCyclePredictor.predict(cycles = emptyList(), fallbackLength = 30)
        assertEquals(PredictionSource.Profile, empty.source)
        assertEquals(30, empty.lengthDays)
        assertEquals(Confidence.Low, empty.confidence)
    }

    @Test
    fun `confidence follows the number of cycles and the spread`() {
        assertEquals(
            Confidence.Low,
            AdaptiveCyclePredictor.predict(cycles(28, 35), fallbackLength = 28).confidence
        )
        assertEquals(
            Confidence.Medium,
            AdaptiveCyclePredictor.predict(cycles(28, 29, 30, 31), fallbackLength = 28).confidence
        )
    }

    @Test
    fun `cycles are built from bleeding evidence, not from one logged day`() {
        val days = listOf(
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 2),
            LocalDate.of(2026, 1, 3),
            // gap of one day inside the same period still counts as one episode
            LocalDate.of(2026, 1, 5),
            LocalDate.of(2026, 1, 29),
            LocalDate.of(2026, 1, 30),
            LocalDate.of(2026, 2, 26)
        )

        val starts = CycleHistory.episodeStarts(days)
        assertEquals(
            listOf(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 1, 29), LocalDate.of(2026, 2, 26)),
            starts
        )
        assertEquals(listOf(28, 28), CycleHistory.completedCycles(days).map { it.lengthDays })
    }

    @Test
    fun `a single logged period proves no cycle`() {
        val oneEpisode = listOf(LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 2))
        assertTrue(CycleHistory.completedCycles(oneEpisode).isEmpty())
    }
}
