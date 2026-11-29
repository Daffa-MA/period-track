package com.athaura.app.domain.insights

import kotlin.math.abs

/** Where in the cycle symptoms pile up. Offsets are negative: -1 is the day before a period starts. */
data class PmsWindow(
    val fromOffset: Int,
    val toOffset: Int,
    val symptom: String?,
    val rateInsideWindow: Double,
    val rateOutsideWindow: Double,
    val cyclesUsed: Int
)

/**
 * Finds the run of days before a period where symptoms are most common.
 *
 * Only days before the period are considered, and only offsets that at least a few cycles actually
 * reached, otherwise one very long cycle would define a "window" nobody else has.
 */
object PmsWindowDetector {

    const val MIN_CYCLES = 3
    private const val MAX_OFFSET = 10
    private const val MIN_WINDOW = 2
    private const val MAX_WINDOW = 6
    private const val MIN_RATE_DIFF = 0.2

    fun detect(
        entries: List<CycleDayEntry>,
        cycleLength: Int
    ): PmsWindow? {
        if (entries.isEmpty()) return null
        if (entries.none { it.entry.symptoms.isNotEmpty() }) return null

        val cycles = entries.map { it.cycleIndex }.distinct().size
        if (cycles < MIN_CYCLES) return null

        // Every logged day counts in the denominator, not only the days that had symptoms:
        // counting symptom days alone makes every rate 100% and hides the pattern it is looking for.
        val byOffset: Map<Int, List<CycleDayEntry>> = entries
            .map { it to (it.cycleDay - cycleLength) }
            .filter { (_, offset) -> offset in -MAX_OFFSET..-1 }
            .groupBy({ it.second }, { it.first })

        if (byOffset.isEmpty()) return null

        val offsets = (-MAX_OFFSET..-1).filter { offset ->
            val days = byOffset[offset].orEmpty()
            days.map { it.cycleIndex }.distinct().size >= MIN_CYCLES
        }
        if (offsets.size < MIN_WINDOW) return null

        var best: Triple<Int, Int, Double>? = null
        for (length in MIN_WINDOW..MAX_WINDOW) {
            offsets.windowed(length).forEach { window ->
                if (window.last() - window.first() != length - 1) return@forEach
                val days = window.flatMap { byOffset[it].orEmpty() }
                if (days.isEmpty()) return@forEach
                val rate = days.count { it.entry.symptoms.isNotEmpty() }.toDouble() / days.size
                if (best == null || rate > best!!.third) {
                    best = Triple(window.first(), window.last(), rate)
                }
            }
        }
        val (from, to, insideRate) = best ?: return null

        val inside = (from..to).flatMap { byOffset[it].orEmpty() }
        val insideCycles = inside.map { it.cycleIndex }.distinct().size
        val outside = byOffset.filterKeys { it !in from..to }.values.flatten()
        if (outside.isEmpty()) return null

        val outsideRate = outside.count { it.entry.symptoms.isNotEmpty() }.toDouble() / outside.size
        if (insideRate - outsideRate < MIN_RATE_DIFF) return null

        // If one symptom dominates inside the window, name it; otherwise describe the window only.
        val dominant = inside.flatMap { it.entry.symptoms }
            .groupingBy { it }
            .eachCount()
            .maxByOrNull { it.value }
            ?.takeIf { it.value >= PatternDetector.MIN_OCCURRENCES && it.value > inside.size / 2 }
            ?.key

        return PmsWindow(
            fromOffset = from,
            toOffset = to,
            symptom = dominant,
            rateInsideWindow = insideRate,
            rateOutsideWindow = outsideRate,
            cyclesUsed = insideCycles
        )
    }
}

data class CycleDayTrend(
    val metric: String,
    val slopePerDay: Double,
    val correlation: Double,
    val daysUsed: Int
)

/**
 * Linear trend of a numeric value (energy, pain) across the cycle.
 *
 * Needs real spread before it claims anything: [MIN_DAYS] logged days and a correlation of at least
 * [MIN_CORRELATION]. A weak slope over four days is noise, not a pattern.
 */
object TrendDetector {

    const val MIN_DAYS = 20
    const val MIN_CORRELATION = 0.3

    fun detect(entries: List<CycleDayEntry>): List<CycleDayTrend> {
        val trends = mutableListOf<CycleDayTrend>()

        val energy = entries.mapNotNull { entry ->
            entry.entry.energyLevel?.let { entry.cycleDay.toDouble() to it.toDouble() }
        }
        energyTrend("energy", energy)?.let { trends += it }

        val pain = entries.mapNotNull { entry ->
            entry.entry.painIntensity?.let { entry.cycleDay.toDouble() to it.toDouble() }
        }
        energyTrend("pain", pain)?.let { trends += it }

        return trends.sortedByDescending { abs(it.correlation) }
    }

    private fun energyTrend(metric: String, points: List<Pair<Double, Double>>): CycleDayTrend? {
        if (points.size < MIN_DAYS) return null
        val n = points.size.toDouble()
        val meanX = points.sumOf { it.first } / n
        val meanY = points.sumOf { it.second } / n
        val sxx = points.sumOf { (it.first - meanX) * (it.first - meanX) }
        val syy = points.sumOf { (it.second - meanY) * (it.second - meanY) }
        if (sxx == 0.0 || syy == 0.0) return null
        val sxy = points.sumOf { (it.first - meanX) * (it.second - meanY) }
        val correlation = sxy / kotlin.math.sqrt(sxx * syy)
        if (abs(correlation) < MIN_CORRELATION) return null
        return CycleDayTrend(
            metric = metric,
            slopePerDay = sxy / sxx,
            correlation = correlation,
            daysUsed = points.size
        )
    }
}
