package com.athaura.app.core.navigation

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.athaura.app.core.animation.Motion
import com.athaura.app.ui.theme.Palette
import com.athaura.app.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.athaura.app.ui.theme.CardBorder
import com.athaura.app.ui.theme.PlumMuted
import com.athaura.app.ui.theme.Rose
import com.athaura.app.ui.theme.RoseFaint
import com.athaura.app.ui.theme.RoseInk

data class BottomNavItem(
    val label: String,
    @DrawableRes val iconRes: Int,
    val route: String,
    val isPrimary: Boolean = false
)

val bottomNavItems = listOf(
    BottomNavItem("Today", R.drawable.ic_home, Screen.Home.route),
    BottomNavItem("Calendar", R.drawable.ic_calendar, Screen.Calendar.route),
    BottomNavItem("Log", R.drawable.ic_plus, Screen.DailyTracking.baseRoute, isPrimary = true),
    BottomNavItem("Insights", R.drawable.ic_graph_up, Screen.Insights.route),
    BottomNavItem("Settings", R.drawable.ic_settings, Screen.Profile.route)
)

@Composable
fun AthauraBottomNavigation(
    currentRoute: String,
    onNavigate: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Palette.cardBorder())
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            bottomNavItems.forEach { item ->
                val selected = currentRoute.substringBefore("?") == item.route
                if (item.isPrimary) {
                    LogNavItem(selected = selected, onClick = { onNavigate(item.route) })
                } else {
                    NavItem(
                        item = item,
                        selected = selected,
                        onClick = { onNavigate(item.route) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavItem(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint by animateColorAsState(
        targetValue = if (selected) Palette.roseInk() else Palette.inkMuted(),
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "navItemTint"
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) Palette.roseFaint() else Color.Transparent,
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "navItemPill"
    )

    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .height(26.dp)
                .background(color = pillColor, shape = RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(item.iconRes),
                contentDescription = item.label,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
        }
        Text(
            text = item.label,
            fontSize = 10.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

@Composable
private fun LogNavItem(
    selected: Boolean,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val haptics = LocalHapticFeedback.current

    // Press shrinks quickly, release overshoots a little, so the button feels physical.
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = if (pressed) {
            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        },
        label = "logButtonPress"
    )

    // The plus turns while held, then unwinds. It is not a permanent close icon:
    // the tap navigates to a screen instead of toggling a menu.
    val iconRotation by animateFloatAsState(
        targetValue = if (pressed) 45f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "logIconRotation"
    )

    val fill by animateColorAsState(
        targetValue = if (selected) Palette.roseInk() else Rose,
        animationSpec = tween(Motion.ChipMs, easing = Motion.Easing),
        label = "logButtonFill"
    )

    // One expanding halo per tap, restarted from zero every time.
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Bubbles: a few fizz drops that rise out of the button and fade, staggered.
    val bubbles = remember { List(BubbleSpecs.size) { Animatable(0f) } }
    val density = LocalDensity.current
    // graphicsLayer works in pixels; the specs are written in dp like the rest of the UI.
    val risePx = remember(density) { BubbleSpecs.map { with(density) { it.rise.toPx() } } }
    val driftPx = remember(density) { BubbleSpecs.map { with(density) { it.drift.toPx() } } }

    Box(contentAlignment = Alignment.Center) {
        bubbles.forEachIndexed { index, anim ->
            val spec = BubbleSpecs[index]
            val rise = risePx[index]
            val drift = driftPx[index]
            Box(
                modifier = Modifier
                    .offset(y = (-20).dp)
                    .graphicsLayer {
                        val p = anim.value
                        translationY = -rise * p
                        translationX = drift * p
                        // Invisible before launch and once spent.
                        alpha = if (p <= 0.01f || p >= 0.99f) 0f else (1f - p) * 0.95f
                        scaleX = spec.scale
                        scaleY = spec.scale
                    }
                    .size(spec.size)
                    .background(Rose, CircleShape)
            )
        }
        Box(
            modifier = Modifier
                .offset(y = (-12).dp)
                .size(44.dp)
                .graphicsLayer {
                    val grow = 1f + pulse.value * 1.15f
                    scaleX = grow
                    scaleY = grow
                    alpha = (1f - pulse.value) * 0.40f
                }
                .background(Rose, CircleShape)
        )
        Column(
            modifier = Modifier
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            pulse.snapTo(0f)
                            pulse.animateTo(1f, tween(460, easing = Motion.Easing))
                        }
                        bubbles.forEachIndexed { index, anim ->
                            val spec = BubbleSpecs[index]
                            scope.launch {
                                delay(spec.delayMs.toLong())
                                anim.snapTo(0f)
                                anim.animateTo(1f, tween(spec.durationMs, easing = Motion.Easing))
                            }
                        }
                        onClick()
                    }
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Box(
                modifier = Modifier
                    .offset(y = (-12).dp)
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .background(color = fill, shape = CircleShape)
                    .border(4.dp, MaterialTheme.colorScheme.surface, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plus),
                    contentDescription = "Log",
                    tint = Color.White,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = iconRotation }
                )
            }
            Text(
                text = "Log",
                fontSize = 10.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) Palette.roseInk() else Palette.inkMuted()
            )
        }
    }
}

private data class BubbleSpec(
    val size: Dp,
    val rise: Dp,
    val drift: Dp,
    val delayMs: Int,
    val durationMs: Int,
    val scale: Float
)

/** Rise in dp, drift in dp, stagger in ms. Small to large, left to right. */
private val BubbleSpecs = listOf(
    BubbleSpec(size = 7.dp, rise = 52.dp, drift = -15.dp, delayMs = 0, durationMs = 700, scale = 1f),
    BubbleSpec(size = 11.dp, rise = 74.dp, drift = 10.dp, delayMs = 80, durationMs = 780, scale = 1f),
    BubbleSpec(size = 6.dp, rise = 62.dp, drift = 18.dp, delayMs = 150, durationMs = 720, scale = 1f),
    BubbleSpec(size = 9.dp, rise = 88.dp, drift = -6.dp, delayMs = 230, durationMs = 820, scale = 1f)
)
