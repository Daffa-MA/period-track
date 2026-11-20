package com.athaura.app.core.animation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

@Composable
fun AnimatedScreen(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(animationSpec = AnimationSpecs.screenTransitionSpec),
        exit = fadeOut(animationSpec = AnimationSpecs.screenTransitionSpec),
        modifier = modifier
    ) {
        content()
    }
}
