package com.athaura.app.core.ui

import androidx.compose.material3.SnackbarHostState

/**
 * App-wide snackbar host state. The single SnackbarHost lives in the root Scaffold,
 * so messages always sit above the bottom navigation instead of overlapping it.
 */
object AppSnackbar {
    val hostState = SnackbarHostState()
}
