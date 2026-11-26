package com.athaura.app.data.local

import com.athaura.app.domain.model.CycleData

/** Cycle baseline straight from the profile the user filled in. Nothing is defaulted. */
object CycleDataProvider {
    fun get(): CycleData {
        val profile = LocalProfileStore.profile.value
        return CycleData(
            lastPeriodStartDate = profile.lastPeriodStart,
            averageCycleLength = profile.cycleLength,
            periodDuration = profile.periodDuration
        )
    }
}
