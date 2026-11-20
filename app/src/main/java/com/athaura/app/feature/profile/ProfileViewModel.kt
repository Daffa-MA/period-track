package com.athaura.app.feature.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.DailyTracking
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.format.DateTimeFormatter

data class ProfileUiState(
    val name: String = "Guest",
    val cycleLength: Int = 28,
    val periodDuration: Int = 5,
    val lastPeriodStart: LocalDate? = null,
    val daysLogged: Int = 0,
    val trackingSince: LocalDate? = null,
    val lastExportPath: String? = null,
    val isDarkMode: Boolean = false,
    val notificationsEnabled: Boolean = false
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    fun logout() {
        viewModelScope.launch { LocalAuthRepository.logout() }
    }

    init {
        viewModelScope.launch {
            LocalProfileStore.profile.collect { profile ->
                _uiState.value = _uiState.value.copy(
                    name = profile.displayName,
                    cycleLength = profile.cycleLength,
                    periodDuration = profile.periodDuration,
                    lastPeriodStart = profile.lastPeriodStart
                )
            }
        }
        viewModelScope.launch {
            LocalTrackingStore.entries.collect { entries ->
                _uiState.value = _uiState.value.copy(
                    daysLogged = entries.size,
                    trackingSince = entries.keys.minOrNull()
                )
            }
        }
    }

    fun rename(newName: String) {
        LocalProfileStore.setDisplayName(newName)
    }

    fun setCycleLength(length: Int) {
        LocalProfileStore.setCycleLength(length)
    }

    fun setPeriodDuration(duration: Int) {
        LocalProfileStore.setPeriodDuration(duration)
    }

    fun setLastPeriodStart(date: LocalDate) {
        LocalProfileStore.setLastPeriodStart(date)
    }

    fun setDarkMode(enabled: Boolean) {
        _uiState.value = _uiState.value.copy(isDarkMode = enabled)
    }

    fun toggleNotifications() {
        _uiState.value = _uiState.value.copy(notificationsEnabled = !_uiState.value.notificationsEnabled)
    }

    /** Writes a real CSV file of the logged days and reports the path back to the UI. */
    fun exportData() {
        viewModelScope.launch {
            val path = withContext(Dispatchers.IO) { writeCsv(LocalTrackingStore.entries.value.values) }
            _uiState.value = _uiState.value.copy(lastExportPath = path)
        }
    }

    fun consumeExportResult() {
        _uiState.value = _uiState.value.copy(lastExportPath = null)
    }

    private fun writeCsv(entries: Collection<DailyTracking>): String? {
        if (entries.isEmpty()) return null
        return runCatching {
            val dir = File(getApplication<Application>().getExternalFilesDir(null), "exports")
            if (!dir.exists()) dir.mkdirs()
            val stamp = LocalDate.now().format(DateTimeFormatter.ISO_DATE)
            val file = File(dir, "athaura-log-$stamp.csv")
            file.bufferedWriter().use { out ->
                out.appendLine("date,mood,flow,pain,energy,symptoms,notes")
                entries.sortedBy { it.date }.forEach { entry ->
                    out.appendLine(
                        listOf(
                            entry.date.toString(),
                            entry.mood.orEmpty(),
                            entry.menstrualFlow.orEmpty(),
                            entry.painIntensity?.toString().orEmpty(),
                            entry.energyLevel?.toString().orEmpty(),
                            entry.symptoms.joinToString("|"),
                            entry.notes.orEmpty().replace("\n", " ")
                        ).joinToString(",") { escapeCsv(it) }
                    )
                }
            }
            file.absolutePath
        }.getOrNull()
    }

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"')) {
            "\"" + value.replace("\"", "\"\"") + "\""
        } else {
            value
        }
    }
}
