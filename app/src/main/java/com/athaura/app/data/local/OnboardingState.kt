package com.athaura.app.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Remembers that the user chose "later" on the setup step, so onboarding does not
 * reappear on every launch. The Home prompt card stays as a permanent reminder.
 */
object OnboardingState {
    private val _skipped = MutableStateFlow(false)
    val skipped: StateFlow<Boolean> = _skipped.asStateFlow()

    fun restore(value: Boolean) {
        _skipped.value = value
    }

    fun setSkipped(value: Boolean) {
        _skipped.value = value
    }
}
