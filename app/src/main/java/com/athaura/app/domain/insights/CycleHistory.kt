package com.athaura.app.domain.insights

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** One completed cycle, measured from the first bleeding day to the next first bleeding day. */
data class CompletedCycle(val start: LocalDate, val lengthDays: Int)

/**
 * Turns logged bleeding days into cycles.
 *
 * The app only stores what the user recorded, so a cycle here is evidence-based: it exists only when
 * two separate bleeding episodes were logged. A single logged day never proves a cycle.
 */
object CycleHistory {

    /**
     * A single unlogged day inside a period must not split it into two episodes, so the gap allowed
     * between logged bleeding days is two days (one skipped day).
     */
    private const val EPISODE_GAP_DAYS = 2L

    /** Cycles outside this window are recording mistakes (double taps, one-day spotting), not data. */
    private val PLAUSIBLE = 10..120

    fun episodeStarts(periodDates: Collection<LocalDate>): List<LocalDate> {
        val sorted = periodDates.distinct().sorted()
        if (sorted.isEmpty()) return emptyList()
        val starts = mutableListOf(sorted.first())
        sorted.zipWithNext { previous, current ->
            if (ChronoUnit.DAYS.between(previous, current) > EPISODE_GAP_DAYS) {
                starts += current
            }
        }
        return starts
    }

    fun completedCycles(periodDates: Collection<LocalDate>): List<CompletedCycle> {
        val starts = episodeStarts(periodDates)
        return starts.zipWithNext { from, to ->
            CompletedCycle(start = from, lengthDays = ChronoUnit.DAYS.between(from, to).toInt())
        }.filter { it.lengthDays in PLAUSIBLE }
    }
}
