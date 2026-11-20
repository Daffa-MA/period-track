package com.athaura.app.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.Flow

/**
 * Holds the user's light/dark preference. null = follow the system setting.
 */
object ThemeController {
    var darkOverride: Boolean? by mutableStateOf(null)
        private set

    private val _changes = MutableStateFlow<Boolean?>(null)

    /** null means "follow the system", which is also the on-disk "no preference" state. */
    val changes: Flow<Boolean?> = _changes

    fun setDark(enabled: Boolean) {
        darkOverride = enabled
        _changes.value = enabled
    }

    fun followSystem() {
        darkOverride = null
        _changes.value = null
    }
}
