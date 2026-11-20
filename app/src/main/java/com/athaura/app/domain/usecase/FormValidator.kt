package com.athaura.app.domain.usecase

sealed class ValidationError {
    object NoMoodSelected : ValidationError()
    object NoFlowSelected : ValidationError()
    object InvalidPainIntensity : ValidationError()
    object InvalidEnergyLevel : ValidationError()
}

data class FormValidationResult(
    val isValid: Boolean,
    val errors: List<ValidationError> = emptyList()
)

class FormValidator {
    fun validateDailyTracking(
        mood: String?,
        flow: String?,
        painIntensity: Int,
        energyLevel: Int
    ): FormValidationResult {
        val errors = mutableListOf<ValidationError>()

        // Mood is optional, but if selected must be valid
        // No validation needed - already controlled by UI

        // Flow is optional, but if selected must be valid
        // No validation needed - already controlled by UI

        // Pain intensity: 0-10
        if (painIntensity < 0 || painIntensity > 10) {
            errors.add(ValidationError.InvalidPainIntensity)
        }

        // Energy level: 1-5
        if (energyLevel < 1 || energyLevel > 5) {
            errors.add(ValidationError.InvalidEnergyLevel)
        }

        return FormValidationResult(
            isValid = errors.isEmpty(),
            errors = errors
        )
    }

    fun getErrorMessage(error: ValidationError): String = when (error) {
        ValidationError.NoMoodSelected -> "Please select a mood"
        ValidationError.NoFlowSelected -> "Please select flow level"
        ValidationError.InvalidPainIntensity -> "Pain level must be between 0-10"
        ValidationError.InvalidEnergyLevel -> "Energy level must be between 1-5"
    }
}
