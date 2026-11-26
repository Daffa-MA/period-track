package com.athaura.app.domain.content

import java.time.LocalDate

/**
 * One general wellbeing tip per day. Chosen by date so the card does not change on every
 * recomposition, and worded as general advice rather than a medical claim.
 */
object DailyTips {
    private val tips = listOf(
        "Water and a short walk help more than you would expect on a heavy day.",
        "Movement you enjoy is easier to keep than a routine you dread.",
        "Sleep does a lot of the work your body needs this week.",
        "A two-minute note about your mood is enough to spot a pattern later.",
        "Heat on your lower back can take the edge off cramps for some people."
    )

    fun tipFor(date: LocalDate): String {
        return tips[Math.floorMod(date.toEpochDay(), tips.size.toLong()).toInt()]
    }
}
