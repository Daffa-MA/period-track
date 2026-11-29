package com.athaura.app.data.reminders

import com.athaura.app.domain.model.CycleState
import com.athaura.app.domain.usecase.CyclePhase

data class NotificationCopy(val title: String, val body: String)

/**
 * What a reminder actually says.
 *
 * The old copy ("How are you feeling today?") could have come from any habit app. These lines are
 * built from the user's own cycle state, so a nudge on cycle day 24 sounds different from one on
 * day 2 — without ever presenting an estimate as a fact.
 *
 * Discreet mode stays available and stays wordless about cycles, because these land on lock
 * screens that other people can see.
 */
object ReminderCopy {

    fun dailyLog(state: CycleState?, discreet: Boolean): NotificationCopy {
        if (discreet) {
            return NotificationCopy(
                title = "Athaura",
                body = "Your check-in is ready when you are."
            )
        }
        if (state == null) {
            return NotificationCopy(
                title = "How is today going?",
                body = "Log a few seconds of how you feel — you can add your cycle date later."
            )
        }

        val day = state.currentCycleDay
        return when (state.phase.phase) {
            CyclePhase.Menstrual -> NotificationCopy(
                title = "Day $day · period days",
                body = if (state.phase.dayInPhase == 1) {
                    "First day noted. Log flow and pain so the next estimate is closer to real."
                } else {
                    "Rest and warmth help today. Tap to log flow and pain."
                }
            )
            CyclePhase.Follicular -> NotificationCopy(
                title = "Day $day · follicular phase",
                body = "Energy usually climbs in these days. How is it for you today?"
            )
            CyclePhase.Ovulation -> NotificationCopy(
                title = "Day $day · ovulation window",
                body = "This is the fertile window of your estimate. Log anything you notice."
            )
            CyclePhase.Luteal -> {
                // Derived from the cycle itself, so the copy cannot disagree with the ring on Home
                // and stays testable without asking the clock.
                val daysToPeriod = state.cycleLength - state.currentCycleDay + 1
                if (daysToPeriod in 0..3) {
                    NotificationCopy(
                        title = "Period expected in $daysToPeriod ${if (daysToPeriod == 1) "day" else "days"}",
                        body = "An estimate, not a certainty. Logging today keeps it accurate."
                    )
                } else {
                    NotificationCopy(
                        title = "Day $day · luteal phase",
                        body = "Mood and sleep often shift now. A quick log catches the pattern."
                    )
                }
            }
        }
    }

    fun periodReminder(daysBefore: Int, cycleLength: Int, discreet: Boolean): NotificationCopy {
        if (discreet) {
            return NotificationCopy(
                title = "Athaura",
                body = "A reminder is waiting for you."
            )
        }
        val title = when {
            daysBefore <= 0 -> "Your period is expected today"
            daysBefore == 1 -> "Period expected tomorrow"
            else -> "Period expected in $daysBefore days"
        }
        return NotificationCopy(
            title = title,
            body = "Based on your $cycleLength-day cycle, so it can shift. Log flow when it starts."
        )
    }
}
