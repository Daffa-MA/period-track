package com.athaura.app.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.local.CycleDataProvider
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

data class InsightsUiState(
    val isLoading: Boolean = true,
    val loggedDays: Int = 0,
    val periodDays: Int = 0,
    val mostCommonMood: String? = null,
    val moodCounts: List<Pair<String, Int>> = emptyList(),
    val symptomCounts: List<Pair<String, Int>> = emptyList(),
    val averagePain: Double? = null,
    val averageEnergy: Double? = null,
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    /** Null until there is at least one logged bleeding episode to learn from. */
    val prediction: com.athaura.app.domain.insights.CyclePrediction? = null,
    val patterns: List<com.athaura.app.domain.insights.SymptomPattern> = emptyList(),
    val pmsWindow: com.athaura.app.domain.insights.PmsWindow? = null,
    val trends: List<com.athaura.app.domain.insights.CycleDayTrend> = emptyList(),
    val cyclesKnown: Int = 0,
    /** Plus unlocks the full history and the analysis; free users get the last 90 days. */
    val isPlus: Boolean = false
) {
    val hasData: Boolean get() = loggedDays > 0
}

class InsightsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState

    init {
        viewModelScope.launch {
            com.athaura.app.data.plus.PlusEntitlement.state.collect {
                _uiState.value = _uiState.value.copy(isPlus = com.athaura.app.data.plus.PlusEntitlement.isPlus())
            }
        }
        viewModelScope.launch {
            LocalProfileStore.profile.collect { profile ->
                _uiState.value = _uiState.value.copy(
                    cycleLength = profile.cycleLength,
                    periodDuration = profile.periodDuration
                )
            }
        }
        val cycleData = CycleDataProvider.get()
        viewModelScope.launch {
            LocalTrackingStore.entries.collect { entries ->
                _uiState.value = buildState(
                    allEntries = entries.values.toList(),
                    cycleLength = cycleData.averageCycleLength,
                    periodDuration = cycleData.periodDuration
                )
            }
        }
    }

    private suspend fun buildState(
        allEntries: List<DailyTracking>,
        cycleLength: Int,
        periodDuration: Int
    ): InsightsUiState {
        val isPlus = com.athaura.app.data.plus.PlusEntitlement.isPlus()
        // Free users see the last 90 days; Plus sees everything they ever logged.
        val entries = if (isPlus) {
            allEntries
        } else {
            val cutoff = java.time.LocalDate.now().minusDays(90)
            allEntries.filter { !it.date.isBefore(cutoff) }
        }
        if (entries.isEmpty()) {
            return InsightsUiState(
                isLoading = false,
                cycleLength = cycleLength,
                periodDuration = periodDuration,
                isPlus = isPlus
            )
        }

        val moodCounts = entries.mapNotNull { it.mood }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }

        val symptomCounts = entries.flatMap { it.symptoms }
            .groupingBy { it }
            .eachCount()
            .toList()
            .sortedByDescending { it.second }

        val cycles = com.athaura.app.domain.insights.CycleHistory.completedCycles(
            entries.filter { !it.menstrualFlow.isNullOrBlank() && it.menstrualFlow != "None" }
                .map { it.date }
        )
        val prediction = com.athaura.app.domain.insights.AdaptiveCyclePredictor.predict(
            cycles = cycles,
            fallbackLength = cycleLength
        )

        // Pattern search is CPU work (1000 shuffles per symptom), so it stays off the main thread.
        // Free users do not see the analysis, so there is no reason to spend the cycles on it.
        val (patterns, pmsWindow, trends) = kotlinx.coroutines.withContext(
            kotlinx.coroutines.Dispatchers.Default
        ) {
            if (!isPlus) return@withContext Triple(emptyList(), null, emptyList())
            val periodDates = entries
                .filter { !it.menstrualFlow.isNullOrBlank() && it.menstrualFlow != "None" }
                .map { it.date }
            val mapped = com.athaura.app.domain.insights.CycleDayMapper.map(entries, periodDates)
            Triple(
                com.athaura.app.domain.insights.PatternDetector.detect(mapped, cycleLength, periodDuration),
                com.athaura.app.domain.insights.PmsWindowDetector.detect(mapped, cycleLength),
                com.athaura.app.domain.insights.TrendDetector.detect(mapped)
            )
        }

        val painValues = entries.mapNotNull { it.painIntensity }
        val energyValues = entries.mapNotNull { it.energyLevel }

        return InsightsUiState(
            isLoading = false,
            loggedDays = entries.size,
            periodDays = entries.count { !it.menstrualFlow.isNullOrBlank() && it.menstrualFlow != "None" },
            mostCommonMood = moodCounts.firstOrNull()?.first,
            moodCounts = moodCounts,
            symptomCounts = symptomCounts,
            averagePain = painValues.takeIf { it.isNotEmpty() }?.average(),
            averageEnergy = energyValues.takeIf { it.isNotEmpty() }?.average(),
            cycleLength = cycleLength,
            periodDuration = periodDuration,
            prediction = prediction,
            patterns = patterns,
            pmsWindow = pmsWindow,
            trends = trends,
            cyclesKnown = cycles.size,
            isPlus = isPlus
        )
    }
}
