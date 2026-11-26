package com.athaura.app.feature.profile

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.reminders.ReminderScheduler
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
    val notificationsEnabled: Boolean = false,
    val avatarPath: String? = null,
    val accounts: List<com.athaura.app.data.auth.AuthUser> = emptyList(),
    /** Set when another account became active, so the screen can rebuild around it. */
    val switchedTo: String? = null,
    val passwordMessage: String? = null,
    val passwordError: String? = null
)

class ProfileViewModel(application: Application) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState

    fun logout() {
        ReminderScheduler.cancelAll(getApplication())
        viewModelScope.launch { LocalAuthRepository.logout() }
    }

    init {
        runCatching { File(getApplication<Application>().filesDir, "avatar.jpg") }
            .getOrNull()
            ?.takeIf { it.exists() }
            ?.let { _uiState.value = _uiState.value.copy(avatarPath = it.absolutePath) }
        refreshAccounts()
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

    /** Copies the picked image into app storage; the gallery copy may disappear. */
    fun saveAvatar(uri: android.net.Uri) {
        val app = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(app.filesDir, "avatar.jpg")
            val copied = runCatching {
                app.contentResolver.openInputStream(uri)?.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                target.exists() && target.length() > 0
            }.getOrDefault(false)
            if (copied) {
                _uiState.value = _uiState.value.copy(avatarPath = target.absolutePath)
            } else {
                _uiState.value = _uiState.value.copy(
                    passwordError = "Could not read that image."
                )
            }
        }
    }

    fun removeAvatar() {
        val app = getApplication<Application>()
        runCatching { File(app.filesDir, "avatar.jpg").delete() }
        _uiState.value = _uiState.value.copy(avatarPath = null)
    }

    fun changePassword(current: String, new: String) {
        viewModelScope.launch {
            val error = LocalAuthRepository.changePassword(current, new)
            _uiState.value = _uiState.value.copy(
                passwordError = error,
                passwordMessage = if (error == null) "Password changed." else null
            )
        }
    }

    fun consumePasswordResult() {
        _uiState.value = _uiState.value.copy(passwordMessage = null, passwordError = null)
    }

    /** Deletes the logged days but keeps the account, for a fresh start. */
    fun deleteLogs() {
        LocalTrackingStore.clear()
    }

    fun refreshAccounts() {
        viewModelScope.launch {
            // Read the accounts first: building the new state before the suspension finished
            // would write back the pre-load snapshot and blank out name/log counts.
            val accounts = LocalAuthRepository.accounts()
            _uiState.value = _uiState.value.copy(accounts = accounts)
        }
    }

    fun switchAccount(email: String) {
        viewModelScope.launch {
            when (LocalAuthRepository.switchTo(email)) {
                is com.athaura.app.data.auth.AuthResult.Success ->
                    _uiState.value = _uiState.value.copy(switchedTo = email)
                is com.athaura.app.data.auth.AuthResult.Failure -> Unit
            }
        }
    }

    /**
     * Consumes the one-shot switch signal. Without this the flag stays set, the retained ViewModel
     * replays it into the rebuilt screen, and the activity recreates itself in a loop.
     */
    fun onSwitchHandled() {
        if (_uiState.value.switchedTo != null) {
            _uiState.value = _uiState.value.copy(switchedTo = null)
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
            if (path == null) {
                // With nothing logged there was no file and no message: the button looked broken.
                com.athaura.app.core.ui.AppSnackbar.hostState.showSnackbar(
                    "Nothing to export yet. Log a day first."
                )
            } else {
                _uiState.value = _uiState.value.copy(lastExportPath = path)
            }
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
