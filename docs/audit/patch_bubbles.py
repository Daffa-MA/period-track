import io

p = 'app/src/main/java/com/athaura/app/core/navigation/BottomNavigation.kt'
s = io.open(p, encoding='utf-8').read()

OLD = '''    // One expanding halo per tap, restarted from zero every time.
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(contentAlignment = Alignment.Center) {'''
NEW = '''    // One expanding halo per tap, restarted from zero every time.
    val pulse = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Bubbles: a few fizz drops that rise out of the button and fade, staggered.
    val bubbles = remember { List(BubbleSpecs.size) { Animatable(0f) } }

    Box(contentAlignment = Alignment.Center) {
        bubbles.forEachIndexed { index, anim ->
            val spec = BubbleSpecs[index]
            Box(
                modifier = Modifier
                    .offset(y = (-12).dp)
                    .graphicsLayer {
                        val p = anim.value
                        translationY = -spec.rise * p
                        translationX = spec.drift * p
                        // Invisible before launch and once spent.
                        alpha = if (p <= 0.01f || p >= 0.99f) 0f else (1f - p) * 0.55f
                        scaleX = spec.scale
                        scaleY = spec.scale
                    }
                    .size(spec.size)
                    .background(Rose, CircleShape)
            )
        }'''
assert OLD in s
s = s.replace(OLD, NEW, 1)

TAP_OLD = '''                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            pulse.snapTo(0f)
                            pulse.animateTo(1f, tween(460, easing = Motion.Easing))
                        }
                        onClick()'''
TAP_NEW = '''                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                        onClick()'''
assert TAP_OLD in s
s = s.replace(TAP_OLD, TAP_NEW, 1)

TAIL = '''
private data class BubbleSpec(
    val size: Dp,
    val rise: Float,
    val drift: Float,
    val delayMs: Int,
    val durationMs: Int,
    val scale: Float
)

/** Rise in dp, drift in dp, stagger in ms. Small to large, left to right. */
private val BubbleSpecs = listOf(
    BubbleSpec(size = 6.dp, rise = 34f, drift = -9f, delayMs = 0, durationMs = 620, scale = 1f),
    BubbleSpec(size = 9.dp, rise = 52f, drift = 7f, delayMs = 70, durationMs = 700, scale = 1f),
    BubbleSpec(size = 5.dp, rise = 44f, drift = 12f, delayMs = 140, durationMs = 660, scale = 1f),
    BubbleSpec(size = 7.dp, rise = 62f, drift = -4f, delayMs = 210, durationMs = 740, scale = 1f)
)
'''
s = s.replace('import androidx.compose.ui.unit.dp', 'import androidx.compose.ui.unit.Dp\nimport androidx.compose.ui.unit.dp', 1)
s = s.replace('import kotlinx.coroutines.launch', 'import kotlinx.coroutines.delay\nimport kotlinx.coroutines.launch', 1)
s = s.rstrip('\n') + '\n' + TAIL

io.open(p, 'w', encoding='utf-8').write(s)
print('bubbles patched')
