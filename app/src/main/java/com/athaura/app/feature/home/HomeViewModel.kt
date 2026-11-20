package com.athaura.app.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.dummy.DummyCycleCalculator
import com.athaura.app.data.dummy.DummyCycleRepository
import com.athaura.app.data.dummy.DummyTrackingRepository
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.LocalTrackingStore
import kotlinx.coroutines.launch
import com.athaura.app.domain.model.CycleState
import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

data class HomeUiState(
    val isLoading: Boolean = false,
    val cycleState: CycleState? = null,
    val todayTracking: DailyTracking? = null,
    val dailyTip: String = "",
    val trackedDates: Set<LocalDate> = emptySet(),
    /** True until the user tells us when their last period started. */
    val needsCycleSetup: Boolean = true,
    val error: String? = null
)

class HomeViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState

    init {
        loadHomeData()
        viewModelScope.launch {
            LocalProfileStore.profile.collect { profile ->
                val cycleState = DummyCycleCalculator.calculateCycleState(DummyCycleRepository.getCycleData())
                _uiState.value = _uiState.value.copy(
                    cycleState = cycleState,
                    needsCycleSetup = profile.lastPeriodStart == null
                )
            }
        }
        viewModelScope.launch {
            LocalTrackingStore.entries.collect { logs ->
                _uiState.value = _uiState.value.copy(
                    todayTracking = logs[LocalDate.now()],
                    trackedDates = logs.keys
                )
            }
        }
    }

    private fun loadHomeData() {
        val cycleData = DummyCycleRepository.getCycleData()
        val cycleState = DummyCycleCalculator.calculateCycleState(cycleData)
        val todayTracking = DummyTrackingRepository.getTodayTracking()
        val tip = DummyTrackingRepository.getTrackingTip()

        _uiState.value = HomeUiState(
            isLoading = false,
            cycleState = cycleState,
            todayTracking = todayTracking,
            dailyTip = tip
        )
    }

    fun getGreeting(): String {
        // LocalDate.atStartOfDay() is always 00:00, which silently pinned this to "Good Evening".
        val hour = LocalTime.now().hour
        val base = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        val name = LocalProfileStore.profile.value.displayName.trim()
        return if (name.isBlank() || name == "Guest") base else "$base, $name"
    }

    fun getDaysUntilNextPeriod(cycleState: CycleState): Int {
        return java.time.temporal.ChronoUnit.DAYS.between(
            LocalDate.now(),
            cycleState.nextPeriodDate
        ).toInt()
    }

    fun formatDate(date: LocalDate): String {
        return date.format(DateTimeFormatter.ofPattern("MMM dd, yyyy"))
    }
}
