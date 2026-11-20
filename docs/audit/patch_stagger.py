import io

# ---------- 1. Stagger helper ----------
p = 'app/src/main/java/com/athaura/app/core/components/StaggeredEntrance.kt'
io.open(p, 'w', encoding='utf-8').write('''package com.athaura.app.core.components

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
''')

# ---------- 2. Motion tokens ----------
p = 'app/src/main/java/com/athaura/app/core/animation/AnimationSpecs.kt'
s = io.open(p, encoding='utf-8').read()
s = s.replace('''    const val NumberMs = 550''', '''    const val NumberMs = 550
    const val CardMs = 280
    const val StaggerMs = 55''')
io.open(p, 'w', encoding='utf-8').write(s)

# ---------- 3. Home staggered entrance ----------
p = 'app/src/main/java/com/athaura/app/feature/home/HomeScreen.kt'
s = io.open(p, encoding='utf-8').read()
home_old = '''            item {
                HomeHeader(
                    greeting = viewModel.getGreeting(),
                    onProfileClick = onProfileClick
                )
            }

            item {
                uiState.cycleState?.let { cycle ->
                    CycleHeroCard(cycleState = cycle)
                }
            }

            item {
                PrimaryButton(
                    text = "Log period",
                    onClick = onQuickLogClick,
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.ic_plus),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }

            item {
                uiState.cycleState?.let { PhaseCard(phase = it.cyclePhaseName) }
            }

            item {
                WeekStrip(
                    trackedDates = uiState.trackedDates,
                    onDayClick = { onQuickLogClick() }
                )
            }

            item {
                TodayFeelings(
                    tracking = uiState.todayTracking,
                    onOpenLog = onQuickLogClick
                )
            }

            item {
                if (uiState.dailyTip.isNotEmpty()) {
                    TipRow(tip = uiState.dailyTip)
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Text(
                        text = "Predictions are estimates based on your logged cycles, not medical advice.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Palette.inkMuted()
                    )
                    Spacer(modifier = Modifier.height(Spacing.xs))
                }
            }'''
home_new = '''            item {
                StaggerIn(0) {
                    HomeHeader(
                        greeting = viewModel.getGreeting(),
                        onProfileClick = onProfileClick
                    )
                }
            }

            item {
                uiState.cycleState?.let { cycle ->
                    StaggerIn(1) { CycleHeroCard(cycleState = cycle) }
                }
            }

            item {
                StaggerIn(2) {
                    PrimaryButton(
                        text = "Log period",
                        onClick = onQuickLogClick,
                        leadingIcon = {
                            Icon(
                                painter = painterResource(R.drawable.ic_plus),
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            item {
                uiState.cycleState?.let { cycle ->
                    StaggerIn(3) { PhaseCard(phase = cycle.cyclePhaseName) }
                }
            }

            item {
                StaggerIn(4) {
                    WeekStrip(
                        trackedDates = uiState.trackedDates,
                        onDayClick = { onQuickLogClick() }
                    )
                }
            }

            item {
                StaggerIn(5) {
                    TodayFeelings(
                        tracking = uiState.todayTracking,
                        onOpenLog = onQuickLogClick
                    )
                }
            }

            item {
                if (uiState.dailyTip.isNotEmpty()) {
                    StaggerIn(6) { TipRow(tip = uiState.dailyTip) }
                }
            }

            item {
                StaggerIn(7) {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                        Text(
                            text = "Predictions are estimates based on your logged cycles, not medical advice.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Palette.inkMuted()
                        )
                        Spacer(modifier = Modifier.height(Spacing.xs))
                    }
                }
            }'''
assert home_old in s
s = s.replace(home_old, home_new, 1)
s = s.replace('import com.athaura.app.core.animation.Motion',
              'import com.athaura.app.core.animation.Motion\nimport com.athaura.app.core.components.StaggerIn', 1)
io.open(p, 'w', encoding='utf-8').write(s)

print('stagger done')
