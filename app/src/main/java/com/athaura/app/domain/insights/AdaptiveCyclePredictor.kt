package com.athaura.app.domain.insights

import kotlin.math.abs
import kotlin.math.roundToInt

enum class Confidence { Low, Medium, High }

/** Where the number came from, so the UI never says "adaptive" when it fell back. */
enum class PredictionSource {
    /** Recency-weighted average of the user's own completed cycles. */
    Adaptive,

    /** Plain mean of the same cycles: the adaptive model did not beat it in backtesting. */
    SimpleAverage,

    /** No usable history; the profile baseline is all we have. */
    Profile
}

data class CyclePrediction(
    val lengthDays: Int,
    val rangeLow: Int,
    val rangeHigh: Int,
    val confidence: Confidence,
    val source: PredictionSource,
    val cyclesUsed: Int
)

/**
 * Predicts the next cycle length from the user's own history.
 *
 * Two deliberate choices keep this honest:
 *  1. Spread comes from the **median absolute deviation**, not the standard deviation, so one 45-day
 *     cycle does not turn a steady 28-day pattern into a meaningless "18–38 days".
 *  2. The adaptive number must **beat a plain average** in backtesting on the same history. If it
 *     cannot, [PredictionSource.SimpleAverage] is reported instead of pretending.
 */
object AdaptiveCyclePredictor {

    private const val MAX_CYCLES = 6
    private const val MIN_RANGE_HALF_WIDTH = 1

    fun predict(
        cycles: List<CompletedCycle>,
        fallbackLength: Int
    ): CyclePrediction {
        val usable = cycles.sortedBy { it.start }.takeLast(MAX_CYCLES)
        if (usable.size < 2) {
            return CyclePrediction(
                lengthDays = fallbackLength,
                rangeLow = fallbackLength,
                rangeHigh = fallbackLength,
                confidence = Confidence.Low,
                source = PredictionSource.Profile,
                cyclesUsed = usable.size
            )
        }

        val lengths = usable.map { it.lengthDays }
        val adaptive = weightedMean(lengths)
        val mean = lengths.average()
        val spread = medianAbsoluteDeviation(lengths)
        val halfWidth = maxOf(MIN_RANGE_HALF_WIDTH, spread.roundToInt())

        val backtest = backtest(usable)
        val source = when {
            backtest == null -> PredictionSource.SimpleAverage
            backtest.adaptiveError <= backtest.averageError -> PredictionSource.Adaptive
            else -> PredictionSource.SimpleAverage
        }
        val chosen = if (source == PredictionSource.Adaptive) adaptive else mean

        return CyclePrediction(
            lengthDays = chosen.roundToInt(),
            rangeLow = (chosen - halfWidth).roundToInt().coerceAtLeast(10),
            rangeHigh = (chosen + halfWidth).roundToInt().coerceAtMost(120),
            confidence = confidenceFor(usable.size, spread),
            source = source,
            cyclesUsed = usable.size
        )
    }

    /** Most recent cycle weighs 1.0, the one before 0.8, and so on. */
    private fun weightedMean(lengths: List<Int>): Double {
        var numerator = 0.0
        var denominator = 0.0
        lengths.reversed().forEachIndexed { index, length ->
            val weight = 1.0 - index * 0.2
            if (weight > 0) {
                numerator += length * weight
                denominator += weight
            }
        }
        return if (denominator == 0.0) lengths.average() else numerator / denominator
    }

    private fun medianAbsoluteDeviation(lengths: List<Int>): Double {
        val centre = median(lengths.map { it.toDouble() })
        return median(lengths.map { abs(it - centre) })
    }

    private fun median(values: List<Double>): Double {
        val sorted = values.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) {
            sorted[middle]
        } else {
            (sorted[middle - 1] + sorted[middle]) / 2.0
        }
    }

    private data class Backtest(val adaptiveError: Double, val averageError: Double)

    /**
     * Walks the history and asks each model to predict the cycle it has not seen yet, starting once
     * three cycles are available. Null when there is not enough history to judge.
     */
    private fun backtest(cycles: List<CompletedCycle>): Backtest? {
        if (cycles.size < 4) return null
        var adaptiveError = 0.0
        var averageError = 0.0
        var folds = 0
        for (index in 3 until cycles.size) {
            val seen = cycles.subList(0, index)
            val actual = cycles[index].lengthDays
            adaptiveError += abs(weightedMean(seen.map { it.lengthDays }) - actual)
            averageError += abs(seen.map { it.lengthDays }.average() - actual)
            folds++
        }
        return if (folds == 0) null else Backtest(adaptiveError / folds, averageError / folds)
    }

    private fun confidenceFor(cyclesUsed: Int, spread: Double): Confidence = when {
        cyclesUsed >= 6 && spread <= 2.0 -> Confidence.High
        cyclesUsed >= 3 && spread <= 4.0 -> Confidence.Medium
        else -> Confidence.Low
    }
}
