package com.fitzy.fitpulse.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.ui.theme.palette
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur

/** The backdrop the panels blur. Null in previews and tests, where panels are only translucent. */
val LocalHaze = compositionLocalOf<HazeState?> { null }

@Composable
fun Modifier.glass(shape: Shape): Modifier {
    val haze = LocalHaze.current
    val p = palette
    val blurred = if (haze == null) {
        clip(shape).background(p.glass)
    } else {
        val style = remember(p) {
            HazeBlurStyle {
                blurRadius(24.dp)
                backgroundColor(p.background)
                colorEffects(listOf(HazeColorEffect.tint(p.glass)))
                // Phones that cannot blur get a more solid panel.
                fallbackColorEffect(HazeColorEffect.tint(p.tile.copy(alpha = 0.88f)))
                noiseFactor(0f)
            }
        }
        clip(shape).hazeBlur(input = HazeInput.Sources(haze), style = style)
    }
    return blurred.border(1.dp, p.edge, shape)
}

/** Large soft shapes and the app's pulse line, so the frosted panels have something to show. */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(palette.background)) {
        val p = palette
        val w = size.width
        val h = size.height
        drawRoundRect(p.shape, Offset(-w * .15f, h * .04f), Size(w * .9f, h * .34f), CornerRadius(w, w))
        drawCircle(p.shape, w * .45f, Offset(w * .95f, h * .66f), alpha = .8f)
        fun line(points: List<Pair<Float, Float>>) = Path().apply {
            points.forEachIndexed { i, (x, y) -> if (i == 0) moveTo(x * w, y * h) else lineTo(x * w, y * h) }
        }
        val pulse = line(listOf(-.05f to .33f, .24f to .33f, .32f to .21f, .45f to .43f, .55f to .16f, .65f to .38f, .71f to .33f, 1.05f to .33f))
        drawPath(pulse, p.accent, alpha = .32f, style = Stroke(12.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        val wave = Path().apply {
            moveTo(0f, h * .8f)
            quadraticTo(w * .25f, h * .73f, w * .5f, h * .8f)
            quadraticTo(w * .75f, h * .87f, w, h * .8f)
        }
        drawPath(wave, p.water, alpha = .25f, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round))
    }
}
