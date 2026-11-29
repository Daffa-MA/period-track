package com.athaura.app.domain.insights

import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.domain.usecase.CyclePhase
import com.athaura.app.domain.usecase.CyclePhaseCalculator
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

/** A logged day placed inside the cycle it belongs to. */
data class CycleDayEntry(
    val date: LocalDate,
    val cycleDay: Int,
    val cycleIndex: Int,
    val entry: DailyTracking
)

/** Symptom that shows up in one phase far more often than in the rest of the cycle. */
data class SymptomPattern(
    val symptom: String,
    val phase: CyclePhase,
    val insideDays: Int,
    val insideOccurrences: Int,
    val outsideDays: Int,
    val outsideOccurrences: Int,
    val pValue: Double,
    val effect: Double
)

/**
 * Places logged days inside their cycle so phase comparisons mean something.
 *
 * The cycle is taken from the user's own bleeding dates, not from a fixed 28-day assumption, so a
 * pattern found here is a pattern in *their* cycle.
 */
object CycleDayMapper {

    fun map(
        entries: Collection<DailyTracking>,
        periodDates: Collection<LocalDate>
    ): List<CycleDayEntry> {
        val starts = CycleHistory.episodeStarts(periodDates)
        if (starts.isEmpty()) return emptyList()
        return entries.sortedBy { it.date }.mapNotNull { entry ->
            val startIndex = starts.indexOfLast { !it.isAfter(entry.date) }
            if (startIndex < 0) return@mapNotNull null
            val start = starts[startIndex]
            val cycleDay = ChronoUnit.DAYS.between(start, entry.date).toInt() + 1
            CycleDayEntry(entry.date, cycleDay, startIndex, entry)
        }
    }
}

/**
 * Finds symptoms that cluster in one phase.
 *
 * Two guards stop this from inventing patterns:
 *  - minimum evidence: at least [MIN_OCCURRENCES] appearances and [MIN_CYCLES] separate cycles;
 *  - a permutation test with a fixed seed, plus a minimum effect size, so a real but tiny difference
 *    is not dressed up as a finding.
 */
object PatternDetector {

    const val MIN_OCCURRENCES = 5
    const val MIN_CYCLES = 3
    const val MIN_EFFECT = 0.25
    const val P_THRESHOLD = 0.05
    private const val PERMUTATIONS = 1000
    private const val SEED = 42L

    fun detect(
        entries: List<CycleDayEntry>,
        cycleLength: Int,
        periodDuration: Int
    ): List<SymptomPattern> {
        if (entries.isEmpty()) return emptyList()
        val ranges = CyclePhaseCalculator.ranges(cycleLength, periodDuration).toMap()
        val phaseOfDay: (Int) -> CyclePhase? = { day ->
            ranges.entries.firstOrNull { day in it.value }?.key
        }

        val symptoms = entries.flatMap { it.entry.symptoms }.distinct()
        val found = mutableListOf<SymptomPattern>()

        for (symptom in symptoms) {
            val flags = entries.map { symptom in it.entry.symptoms }
            val phases = entries.map { phaseOfDay(it.cycleDay) }
            val distinctCycles = entries.map { it.cycleIndex }.distinct().size
            if (distinctCycles < MIN_CYCLES) continue
            if (flags.count { it } < MIN_OCCURRENCES) continue

            for (phase in CyclePhase.entries) {
                val insideIndexes = phases.indices.filter { phases[it] == phase }
                val outsideIndexes = phases.indices.filter { phases[it] != null && phases[it] != phase }
                if (insideIndexes.isEmpty() || outsideIndexes.isEmpty()) continue

                val insideRate = insideIndexes.count { flags[it] }.toDouble() / insideIndexes.size
                val outsideRate = outsideIndexes.count { flags[it] }.toDouble() / outsideIndexes.size
                val effect = insideRate - outsideRate
                if (effect < MIN_EFFECT) continue

                val observed = insideIndexes.count { flags[it] }
                val pValue = permutationPValue(
                    flags = flags,
                    insideIndexes = insideIndexes,
                    observed = observed
                )
                if (pValue > P_THRESHOLD) continue

                found += SymptomPattern(
                    symptom = symptom,
                    phase = phase,
                    insideDays = insideIndexes.size,
                    insideOccurrences = observed,
                    outsideDays = outsideIndexes.size,
                    outsideOccurrences = outsideIndexes.count { flags[it] },
                    pValue = pValue,
                    effect = effect
                )
            }
        }

        // Strongest first: biggest gap, then strongest evidence.
        return found.sortedWith(compareByDescending<SymptomPattern> { it.effect }.thenBy { it.pValue })
    }

    /**
     * How often a random reshuffle of the same logged days produces at least this much clustering.
     * Fixed seed keeps the result reproducible between runs and testable.
     */
    private fun permutationPValue(
        flags: List<Boolean>,
        insideIndexes: List<Int>,
        observed: Int
    ): Double {
        if (insideIndexes.size == flags.size) return 1.0
        val random = Random(SEED)
        val pool = flags.toMutableList()
        var atLeastAsExtreme = 0
        repeat(PERMUTATIONS) {
            pool.shuffle(random)
            val count = insideIndexes.count { pool[it] }
            if (count >= observed) atLeastAsExtreme++
        }
        return (atLeastAsExtreme + 1).toDouble() / (PERMUTATIONS + 1)
    }
}
