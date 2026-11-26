package com.athaura.app.feature.calendar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.local.CycleDataProvider
import com.athaura.app.domain.usecase.CycleStateCalculator
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.CycleState
import com.athaura.app.domain.usecase.CalendarCalculator
import com.athaura.app.domain.usecase.CalendarDayState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class CalendarUiState(
    val isLoading: Boolean = false,
    val currentMonth: YearMonth = YearMonth.now(),
    val days: List<CalendarDayState> = emptyList(),
    val selectedDate: LocalDate? = null,
    val cycleState: CycleState? = null,
    val loggedThisMonth: Int = 0,
    val periodDaysLogged: Int = 0,
    val ovulationDate: LocalDate? = null,
    val fertileStart: LocalDate? = null,
    val fertileEnd: LocalDate? = null,
    /** True until the user sets a last-period date: predictions are not available. */
    val needsCycleSetup: Boolean = true,
    val error: String? = null
)

class CalendarViewModel : ViewModel() {
    private val calculator = CalendarCalculator()

    private val _uiState = MutableStateFlow(CalendarUiState(isLoading = true))
    val uiState: StateFlow<CalendarUiState> = _uiState

    init {
        loadMonth(YearMonth.now())
        viewModelScope.launch {
            LocalTrackingStore.entries.collect { loadMonth(_uiState.value.currentMonth) }
        }
        viewModelScope.launch {
            LocalProfileStore.profile.collect { loadMonth(_uiState.value.currentMonth) }
        }
    }

    fun loadMonth(yearMonth: YearMonth) {
        val cycleData = CycleDataProvider.get()
        val tracked = LocalTrackingStore.trackedDates()
        val loggedPeriods = LocalTrackingStore.periodDates()
        val days = calculator.generateMonth(
            yearMonth,
            cycleData.lastPeriodStartDate,
            cycleData.averageCycleLength,
            cycleData.periodDuration,
            tracked,
            loggedPeriods
        )

        val ovulation = days.firstOrNull { it.isOvulationDay }?.date
        val fertileDays = days.filter { it.isFertileDay || it.isOvulationDay }.map { it.date }

        _uiState.value = CalendarUiState(
            isLoading = false,
            currentMonth = yearMonth,
            days = days,
            cycleState = CycleStateCalculator.calculate(cycleData),
            loggedThisMonth = days.count { it.hasTracking },
            periodDaysLogged = days.count { it.isPeriodDay },
            ovulationDate = ovulation,
            fertileStart = fertileDays.minOrNull(),
            fertileEnd = fertileDays.maxOrNull(),
            needsCycleSetup = LocalProfileStore.profile.value.lastPeriodStart == null
        )
    }

    fun previousMonth() {
        loadMonth(calculator.getPreviousMonth(_uiState.value.currentMonth))
    }

    fun nextMonth() {
        loadMonth(calculator.getNextMonth(_uiState.value.currentMonth))
    }

    fun jumpToToday() {
        loadMonth(YearMonth.now())
    }

    fun selectDate(date: LocalDate) {
        _uiState.value = _uiState.value.copy(selectedDate = date)
    }
}
