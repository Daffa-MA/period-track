package com.athaura.app.core.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.athaura.app.ui.theme.Palette
import com.athaura.app.ui.theme.Lavender
import com.athaura.app.ui.theme.Rose
import com.athaura.app.ui.theme.RoseFaint
import com.athaura.app.ui.theme.RoseLight
import com.athaura.app.core.animation.Motion
import com.athaura.app.ui.theme.SurfaceLavender

@Composable
fun CycleRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    strokeWidth: Dp = 9.dp,
    ringColor: Color = Rose,
    trackColor: Color = Palette.roseFaint()
) {
    val animatedProgress by androidx.compose.animation.core.animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = androidx.compose.animation.core.tween(
            durationMillis = Motion.RingMs,
            easing = Motion.Easing
        ),
        label = "cycleRingSweep"
    )
    val enter = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0.92f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        enter.animateTo(
            targetValue = 1f,
            animationSpec = androidx.compose.animation.core.tween(
                durationMillis = Motion.RingMs,
                easing = Motion.Easing
            )
        )
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer(scaleX = enter.value, scaleY = enter.value),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = strokeWidth.toPx()
            val inset = stroke / 2f
            val arcSize = Size(this.size.width - stroke, this.size.height - stroke)
            val topLeft = Offset(inset, inset)

            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke)
            )
            drawArc(
                color = ringColor,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
            )
        }
        Flower(size = size * 0.58f)
    }
}

@Composable
fun Flower(
    size: Dp = 76.dp,
    petalColor: Color = Palette.roseLight(),
    centerColor: Color = Rose,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val d = this.size.minDimension
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val petalW = d * 0.34f
        val petalH = d * 0.30f
        val distance = d * 0.20f

        repeat(4) { index ->
            rotate(degrees = 90f * index, pivot = center) {
                drawOval(
                    color = petalColor,
                    topLeft = Offset(
                        x = center.x - petalW / 2f,
                        y = center.y - distance - petalH
                    ),
                    size = Size(petalW, petalH)
                )
            }
        }
        drawCircle(color = centerColor, radius = d * 0.085f, center = center)
    }
}

@Composable
fun FlowerBadge(
    size: Dp = 40.dp,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Flower(
            size = size,
            petalColor = Lavender.copy(alpha = 0.55f),
            centerColor = Palette.surfaceLavender()
        )
    }
}