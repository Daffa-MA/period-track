package com.athaura.app.feature.insights

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.dummy.DummyCycleRepository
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
    val periodDuration: Int = 5
) {
    val hasData: Boolean get() = loggedDays > 0
}

class InsightsViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(InsightsUiState())
    val uiState: StateFlow<InsightsUiState> = _uiState

    init {
        viewModelScope.launch {
            LocalProfileStore.profile.collect { profile ->
                _uiState.value = _uiState.value.copy(
                    cycleLength = profile.cycleLength,
                    periodDuration = profile.periodDuration
                )
            }
        }
        val cycleData = DummyCycleRepository.getCycleData()
        viewModelScope.launch {
            LocalTrackingStore.entries.collect { entries ->
                _uiState.value = buildState(
                    entries = entries.values.toList(),
                    cycleLength = cycleData.averageCycleLength,
                    periodDuration = cycleData.periodDuration
                )
            }
        }
    }

    private fun buildState(
        entries: List<DailyTracking>,
        cycleLength: Int,
        periodDuration: Int
    ): InsightsUiState {
        if (entries.isEmpty()) {
            return InsightsUiState(
                isLoading = false,
                cycleLength = cycleLength,
                periodDuration = periodDuration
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
            periodDuration = periodDuration
        )
    }
}
