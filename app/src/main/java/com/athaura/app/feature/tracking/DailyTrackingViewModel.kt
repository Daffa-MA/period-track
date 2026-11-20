package com.athaura.app.feature.tracking

import androidx.lifecycle.ViewModel
import com.athaura.app.data.local.LocalTrackingStore
import com.athaura.app.domain.model.DailyTracking
import com.athaura.app.domain.usecase.FormValidator
import com.athaura.app.domain.usecase.ValidationError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.LocalDate

data class TrackingUiState(
    val date: LocalDate = LocalDate.now(),
    val selectedMood: String? = null,
    val selectedSymptoms: Set<String> = emptySet(),
    val selectedFlow: String? = null,
    val painIntensity: Int = 0,
    val energyLevel: Int = 3,
    val notes: String = "",
    val isLoading: Boolean = false,
    val isSaved: Boolean = false,
    val error: String? = null,
    val validationErrors: List<ValidationError> = emptyList(),
    /** Pain and energy always have a value, so track whether the user actually touched them. */
    val painTouched: Boolean = false,
    val energyTouched: Boolean = false,
    val hasSavedEntry: Boolean = false
) {
    val totalSections = 6

    val filledSections: Int
        get() = listOf(
            selectedMood != null,
            selectedSymptoms.isNotEmpty(),
            selectedFlow != null,
            painTouched,
            energyTouched,
            notes.isNotBlank()
        ).count { it }

    val canSave: Boolean get() = filledSections > 0
}

class DailyTrackingViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(TrackingUiState())
    val uiState: StateFlow<TrackingUiState> = _uiState

    private val validator = FormValidator()

    init {
        // Opening the screen for today must show today's saved entry, not a blank form
        // that would silently overwrite it.
        loadFor(_uiState.value.date)
    }

    /** Point the form at a specific day (calendar selection) and load that day's entry. */
    fun setDate(date: LocalDate) {
        if (date == _uiState.value.date) return
        loadFor(date)
    }

    private fun loadFor(date: LocalDate) {
        val existing = LocalTrackingStore.entryFor(date)
        _uiState.value = if (existing == null) {
            TrackingUiState(date = date)
        } else {
            TrackingUiState(
                date = date,
                selectedMood = existing.mood,
                selectedSymptoms = existing.symptoms.toSet(),
                selectedFlow = existing.menstrualFlow,
                painIntensity = existing.painIntensity ?: 0,
                energyLevel = existing.energyLevel ?: 3,
                notes = existing.notes.orEmpty(),
                painTouched = existing.painIntensity != null,
                energyTouched = existing.energyLevel != null,
                hasSavedEntry = true
            )
        }
    }

    val moodOptions = listOf("Happy", "Calm", "Sad", "Anxious", "Irritable", "Stressed", "Other")
    val symptomOptions = listOf("Cramps", "Headache", "Bloating", "Acne", "Fatigue", "Breast tenderness", "Nausea", "Back pain")
    val flowOptions = listOf("Spotting", "Light", "Medium", "Heavy")

    fun setMood(mood: String) {
        _uiState.value = _uiState.value.copy(selectedMood = mood, error = null)
    }

    fun toggleSymptom(symptom: String) {
        val current = _uiState.value.selectedSymptoms
        val updated = if (current.contains(symptom)) {
            current - symptom
        } else {
            current + symptom
        }
        _uiState.value = _uiState.value.copy(selectedSymptoms = updated, error = null)
    }

    fun setFlow(flow: String) {
        _uiState.value = _uiState.value.copy(selectedFlow = flow, error = null)
    }

    fun setPainIntensity(intensity: Int) {
        _uiState.value = _uiState.value.copy(
            painIntensity = intensity.coerceIn(0, 10),
            painTouched = true,
            error = null
        )
    }

    fun setEnergyLevel(level: Int) {
        _uiState.value = _uiState.value.copy(
            energyLevel = level.coerceIn(1, 5),
            energyTouched = true,
            error = null
        )
    }

    fun setNotes(notes: String) {
        _uiState.value = _uiState.value.copy(notes = notes, error = null)
    }

    fun saveTracking() {
        val state = _uiState.value
        if (!state.canSave) {
            _uiState.value = state.copy(error = "Add at least one detail before saving.")
            return
        }
        val validationResult = validator.validateDailyTracking(
            mood = state.selectedMood,
            flow = state.selectedFlow,
            painIntensity = state.painIntensity,
            energyLevel = state.energyLevel
        )

        if (!validationResult.isValid) {
            _uiState.value = _uiState.value.copy(
                validationErrors = validationResult.errors,
                error = validationResult.errors.firstOrNull()?.let { validator.getErrorMessage(it) }
            )
            return
        }

        LocalTrackingStore.save(
            DailyTracking(
                date = state.date,
                mood = state.selectedMood,
                symptoms = state.selectedSymptoms.toList(),
                menstrualFlow = state.selectedFlow,
                painIntensity = if (state.painTouched) state.painIntensity else null,
                energyLevel = if (state.energyTouched) state.energyLevel else null,
                notes = state.notes.ifBlank { null }
            )
        )
        _uiState.value = _uiState.value.copy(isSaved = true)
    }

    fun resetForm() {
        _uiState.value = TrackingUiState()
    }
}

