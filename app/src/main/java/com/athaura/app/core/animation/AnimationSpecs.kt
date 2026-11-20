package com.athaura.app.core.animation

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/** One place for the app's motion language. */
object Motion {
    const val TabMs = 220
    const val DetailMs = 300
    const val ChipMs = 180
    const val RingMs = 900
    const val NumberMs = 550
    const val CardMs = 280
    const val StaggerMs = 55

    val Easing = androidx.compose.animation.core.FastOutSlowInEasing
    val Standard = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0f, 0f, 1f)
}

object AnimationSpecs {
    // Screen transitions: 250-350ms
    val screenTransitionMs = 300
    val screenTransitionSpec: FiniteAnimationSpec<Float> = tween(screenTransitionMs)

    // Button/interactive: 100-150ms spring
    val interactionSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessLow
    )

    // Progress updates: smooth spring
    val progressSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessLow
    )

    // Chip selection: quick fade
    val chipSelectionMs = 150
    val chipSelectionSpec: FiniteAnimationSpec<Float> = tween(chipSelectionMs)

    // Card entrance: 200ms
    val cardEntranceMs = 200
    val cardEntranceSpec: FiniteAnimationSpec<Float> = tween(cardEntranceMs)
}

// Scale constants for interactions
object ScaleSpecs {
    val buttonPressScale = 0.98f
    val normalScale = 1f
    val hoverScale = 1.02f
}

// Duration constants
object DurationMs {
    const val VeryFast = 100
    const val Fast = 150
    const val Normal = 300
    const val Slow = 500
}
