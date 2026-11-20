package com.athaura.app.domain.usecase

import java.time.LocalDate

enum class CyclePhase(val label: String) {
    Menstrual("Menstruation"),
    Follicular("Follicular"),
    Ovulation("Ovulation"),
    Luteal("Luteal")
}

/**
 * Where today sits inside the current phase.
 * [dayInPhase] is 1-based; [totalDays] is the length of the phase, not the cycle.
 */
data class PhaseInfo(
    val phase: CyclePhase,
    val dayInPhase: Int,
    val totalDays: Int,
    val endsOn: LocalDate
) {
    val label: String get() = phase.label
    val progress: Float get() = if (totalDays <= 0) 0f else dayInPhase.toFloat() / totalDays
    val daysLeft: Int get() = (totalDays - dayInPhase).coerceAtLeast(0)
}

/**
 * Phases follow the textbook model: ovulation sits 14 days before the next period,
 * the menstrual phase lasts as long as the user's period, and the luteal phase is
 * everything after ovulation. No fixed 28-day assumptions.
 */
object CyclePhaseCalculator {

    fun ovulationDay(cycleLength: Int): Int {
        val length = cycleLength.coerceAtLeast(12)
        val latest = (length - 6).coerceAtLeast(7)
        return (length - 14).coerceIn(6, latest)
    }

    /** Ordered, non-overlapping day ranges. A phase can be empty on very short cycles. */
    fun ranges(cycleLength: Int, periodDuration: Int): List<Pair<CyclePhase, IntRange>> {
        val length = cycleLength.coerceAtLeast(10)
        val bleed = periodDuration.coerceIn(1, 10).coerceAtMost(length - 1)
        val ovulation = ovulationDay(length)
        val ovulationStart = (ovulation - 1).coerceAtLeast(bleed + 1)
        val ovulationEnd = (ovulation + 1).coerceAtMost(length - 1).coerceAtLeast(ovulationStart)

        return buildList {
            add(CyclePhase.Menstrual to 1..bleed)
            add(CyclePhase.Follicular to (bleed + 1)..(ovulationStart - 1))
            add(CyclePhase.Ovulation to ovulationStart..ovulationEnd)
            add(CyclePhase.Luteal to (ovulationEnd + 1)..length)
        }
    }

    fun forDay(
        cycleDay: Int,
        cycleLength: Int,
        periodDuration: Int,
        cycleStartDate: LocalDate
    ): PhaseInfo {
        val length = cycleLength.coerceAtLeast(10)
        val day = cycleDay.coerceIn(1, length)
        val ranges = ranges(length, periodDuration)
        val match = ranges.firstOrNull { day in it.second }
            ?: ranges.firstOrNull { it.second.first <= day }
            ?: ranges.first()
        val range = match.second
        val safeRange = if (range.isEmpty()) (day..day) else range
        return PhaseInfo(
            phase = match.first,
            dayInPhase = (day - safeRange.first + 1).coerceAtLeast(1),
            totalDays = safeRange.last - safeRange.first + 1,
            endsOn = cycleStartDate.plusDays((safeRange.last - 1).toLong())
        )
    }
}
