package com.fitzy.fitpulse.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.ui.theme.Emerald

// Compose scales these by the system animator setting, so "Remove animations" turns them off.
private const val DURATION = 700

/** 0 to 1 once, when the caller first appears. */
@Composable
fun reveal(delayMillis: Int = 0): State<Float> {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) { progress.animateTo(1f, tween(DURATION, delayMillis, FastOutSlowInEasing)) }
    return progress.asState()
}

/** Counts from zero on first appearance, then from the old value to the new one. */
@Composable
fun countUp(target: Int): Int {
    val value = remember { Animatable(0, Int.VectorConverter) }
    LaunchedEffect(target) { value.animateTo(target, tween(DURATION, easing = FastOutSlowInEasing)) }
    return value.value
}

/** Tiles fade and rise in order. */
@Composable
fun Modifier.rise(order: Int): Modifier {
    val progress by reveal(order * 60)
    return graphicsLayer {
        alpha = progress
        translationY = (1 - progress) * 24.dp.toPx()
    }
}

/** The app's pulse line, drawn left to right. Decorative. */
@Composable
fun PulseLine(modifier: Modifier = Modifier) {
    val progress by reveal(200)
    Canvas(modifier) {
        val points = listOf(0f to .6f, .25f to .6f, .38f to .25f, .55f to .95f, .7f to .1f, .8f to .6f, 1f to .6f)
        val path = Path().apply {
            points.forEachIndexed { i, (x, y) ->
                if (i == 0) moveTo(x * size.width, y * size.height) else lineTo(x * size.width, y * size.height)
            }
        }
        clipRect(right = size.width * progress) {
            drawPath(path, Emerald, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}
