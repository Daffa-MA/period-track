package com.athaura.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.athaura.app.core.navigation.AthauraNavigation
import com.athaura.app.data.auth.LocalAuthRepository
import com.athaura.app.data.local.LocalProfileStore
import com.athaura.app.data.local.OnboardingState
import com.athaura.app.feature.auth.AuthFlow
import com.athaura.app.feature.onboarding.OnboardingFlow

/**
 * One gate for the whole app: signed out -> auth, signed in but missing the cycle baseline ->
 * setup, otherwise the tracker. Keeping the order here means no screen has to guess.
 */
@Composable
fun AthauraRoot(openLogOnStart: androidx.compose.runtime.MutableState<Boolean>? = null) {
    val session by LocalAuthRepository.session.collectAsState()
    val profile by LocalProfileStore.profile.collectAsState()
    val skippedOnboarding by OnboardingState.skipped.collectAsState()

    when {
        session == null -> AuthFlow()
        profile.lastPeriodStart == null && !skippedOnboarding -> OnboardingFlow()
        else -> AthauraNavigation(
            openLogOnStart = openLogOnStart?.value == true,
            onLogOpened = { openLogOnStart?.value = false }
        )
    }
}
