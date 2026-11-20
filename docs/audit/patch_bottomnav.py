import io

p = 'app/src/main/java/com/athaura/app/core/navigation/BottomNavigation.kt'
s = io.open(p, encoding='utf-8').read()

NAV_ITEM_OLD = '''private fun NavItem(
    item: BottomNavItem,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column('''
NAV_ITEM_NEW = '''private fun NavItem(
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

    Column('''
assert NAV_ITEM_OLD in s
s = s.replace(NAV_ITEM_OLD, NAV_ITEM_NEW, 1)

PILL_OLD = '''                .background(
                    color = if (selected) Palette.roseFaint() else Color.Transparent,
                    shape = RoundedCornerShape(999.dp)
                )'''
PILL_NEW = '''                .background(color = pillColor, shape = RoundedCornerShape(999.dp))'''
assert PILL_OLD in s
s = s.replace(PILL_OLD, PILL_NEW, 1)

TINT_OLD = '''                tint = if (selected) Palette.roseInk() else Palette.inkMuted(),
                modifier = Modifier.size(20.dp)'''
TINT_NEW = '''                tint = tint,
                modifier = Modifier.size(20.dp)'''
assert TINT_OLD in s
s = s.replace(TINT_OLD, TINT_NEW, 1)

LABEL_OLD = '''            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Palette.roseInk() else Palette.inkMuted()'''
LABEL_NEW = '''            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint'''
assert LABEL_OLD in s
s = s.replace(LABEL_OLD, LABEL_NEW, 1)

start = s.index('@Composable\nprivate fun LogNavItem(')
end = s.index('}\n', s.index('color = if (selected) Palette.roseInk() else Palette.inkMuted()'))
# find the closing brace of the function: last '}\n' before next '@Composable' after start
nxt = s.find('@Composable', start + 10)
chunk = s[start:nxt]
LOG_OLD = chunk
LOG_NEW = '''@Composable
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

    Box(contentAlignment = Alignment.Center) {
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

'''
s = s.replace(LOG_OLD, LOG_NEW, 1)

IMPORTS_OLD = 'import androidx.annotation.DrawableRes'
IMPORTS_NEW = '''import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween'''
s = s.replace(IMPORTS_OLD, IMPORTS_NEW, 1)

s = s.replace('import androidx.compose.foundation.clickable',
              'import androidx.compose.foundation.clickable\nimport androidx.compose.foundation.interaction.MutableInteractionSource\nimport androidx.compose.foundation.interaction.collectIsPressedAsState', 1)
s = s.replace('import androidx.compose.runtime.Composable',
              'import androidx.compose.runtime.Composable\nimport androidx.compose.runtime.getValue\nimport androidx.compose.runtime.remember\nimport androidx.compose.runtime.rememberCoroutineScope', 1)
s = s.replace('import androidx.compose.ui.Alignment',
              'import androidx.compose.ui.Alignment\nimport androidx.compose.ui.graphics.graphicsLayer\nimport androidx.compose.ui.hapticfeedback.HapticFeedbackType\nimport androidx.compose.ui.platform.LocalHapticFeedback', 1)
s = s.replace('import com.athaura.app.ui.theme.Palette',
              'import com.athaura.app.core.animation.Motion\nimport com.athaura.app.ui.theme.Palette', 1)
s = s.replace('import com.athaura.app.R', 'import com.athaura.app.R\nimport kotlinx.coroutines.launch', 1)

io.open(p, 'w', encoding='utf-8').write(s)
print('bottom nav patched')
