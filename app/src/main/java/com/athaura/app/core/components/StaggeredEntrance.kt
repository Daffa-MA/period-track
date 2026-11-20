package com.athaura.app.core.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import com.athaura.app.core.animation.Motion
import kotlinx.coroutines.delay

/**
 * Fades and lifts a block into place, [index] steps late.
 * Used so a screen assembles top-to-bottom instead of appearing all at once.
 */
@Composable
fun StaggerIn(
    index: Int,
    content: @Composable () -> Unit
) {
    val state = remember { MutableTransitionState(false) }

    LaunchedEffect(Unit) {
        if (index > 0) delay(index * Motion.StaggerMs.toLong())
        state.targetState = true
    }

    AnimatedVisibility(
        visibleState = state,
        enter = fadeIn(animationSpec = tween(Motion.CardMs, easing = Motion.Easing)) +
            slideInVertically(
                animationSpec = tween(Motion.CardMs, easing = Motion.Easing),
                initialOffsetY = { it / 8 }
            )
    ) {
        content()
    }
}
