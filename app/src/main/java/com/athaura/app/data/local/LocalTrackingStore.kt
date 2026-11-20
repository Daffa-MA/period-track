package com.athaura.app.data.local

import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.time.LocalDate

/**
 * In-memory view of the daily logs. [Persistence] hydrates it at startup and writes
 * changes back, so the UI stays synchronous while the data survives restarts.
 */
object LocalTrackingStore {
    private val _entries = MutableStateFlow<Map<LocalDate, DailyTracking>>(emptyMap())
    val entries: StateFlow<Map<LocalDate, DailyTracking>> = _entries.asStateFlow()

    fun save(tracking: DailyTracking) {
        _entries.update { it + (tracking.date to tracking) }
    }

    fun entryFor(date: LocalDate): DailyTracking? = _entries.value[date]

    fun trackedDates(): Set<LocalDate> = _entries.value.keys

    /** Days the user actually recorded a flow for — the only real period evidence we have. */
    fun periodDates(): Set<LocalDate> = _entries.value.values
        .filter { !it.menstrualFlow.isNullOrBlank() && it.menstrualFlow != "None" }
        .map { it.date }
        .toSet()

    /** Used once at startup to load what was on disk. */
    fun replaceAll(entries: Map<LocalDate, DailyTracking>) {
        _entries.value = entries
    }

    fun clear() {
        _entries.value = emptyMap()
    }
}
