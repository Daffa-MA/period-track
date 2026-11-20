package com.athaura.app.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Cycle baseline the user actually set. Until persistence lands (DataStore) this
 * lives for the session only, but every screen reads it instead of hardcoded numbers.
 */
data class CycleProfile(
    val displayName: String = "Guest",
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    /** First day of the last period. null until the user tells us. */
    val lastPeriodStart: java.time.LocalDate? = null
)

object LocalProfileStore {
    private val _profile = MutableStateFlow(CycleProfile())
    val profile: StateFlow<CycleProfile> = _profile.asStateFlow()

    fun setDisplayName(name: String) {
        _profile.update { it.copy(displayName = name.trim().ifBlank { "Guest" }) }
    }

    fun setCycleLength(days: Int) {
        _profile.update { it.copy(cycleLength = days.coerceIn(21, 40)) }
    }

    fun setPeriodDuration(days: Int) {
        _profile.update { it.copy(periodDuration = days.coerceIn(1, 10)) }
    }

    fun setLastPeriodStart(date: java.time.LocalDate?) {
        _profile.update { it.copy(lastPeriodStart = date) }
    }

    /** Used once at startup to load what was on disk. */
    fun replace(profile: CycleProfile) {
        _profile.value = profile
    }
}
