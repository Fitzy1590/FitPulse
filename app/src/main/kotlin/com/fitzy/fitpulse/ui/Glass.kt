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
import androidx.compose.ui.graphics.Brush
import com.fitzy.fitpulse.ui.theme.Scene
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
    // Neon panels are edged in the icon's cyan-to-green.
    return if (p.scene == Scene.RINGS) {
        blurred.border(1.dp, Brush.linearGradient(listOf(p.water.copy(alpha = .7f), p.accent.copy(alpha = .15f), p.accent.copy(alpha = .6f))), shape)
    } else {
        blurred.border(1.dp, p.edge, shape)
    }
}

/** Each theme's own scene, so the frosted panels have something to show. */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(palette.background)) {
        val p = palette
        val w = size.width
        val h = size.height
        fun line(width: Float) = Stroke(width.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun pulse(y: Float, color: androidx.compose.ui.graphics.Color, alpha: Float, width: Float) {
            val path = Path()
            listOf(-.05f to 0f, .24f to 0f, .32f to -.12f, .45f to .1f, .55f to -.17f, .65f to .05f, .71f to 0f, 1.05f to 0f)
                .forEachIndexed { i, (x, dy) -> if (i == 0) path.moveTo(x * w, (y + dy) * h) else path.lineTo(x * w, (y + dy) * h) }
            drawPath(path, color, alpha = alpha, style = line(width))
        }
        when (p.scene) {
            Scene.PULSE -> {
                drawRoundRect(p.shape, Offset(-w * .15f, h * .04f), Size(w * .9f, h * .34f), CornerRadius(w, w))
                drawCircle(p.shape, w * .45f, Offset(w * .95f, h * .66f), alpha = .8f)
                pulse(.33f, p.accent, .16f, 10f)
                pulse(.82f, p.water, .1f, 6f)
            }
            Scene.RINGS -> {
                drawCircle(Brush.radialGradient(listOf(p.shape, p.background), Offset(w * .5f, h * .22f), w), w, Offset(w * .5f, h * .22f))
                pulse(.26f, p.water, .45f, 5f)
                for (i in 1..5) {
                    val rx = w * (.18f + i * .14f)
                    drawOval(
                        if (i % 2 == 0) p.water else p.accent, Offset(w / 2 - rx, h * .88f - rx / 4), Size(rx * 2, rx / 2),
                        alpha = .5f - i * .07f, style = line(2f),
                    )
                }
            }
            Scene.EMBERS -> {
                fun tongue(x: Float, top: Float, width: Float, color: androidx.compose.ui.graphics.Color, alpha: Float) {
                    val path = Path().apply {
                        moveTo(x * w, top * h)
                        cubicTo((x + width * .2f) * w, (top + .2f) * h, (x + width) * w, (top + .3f) * h, (x + width * .6f) * w, h * 1.05f)
                        lineTo((x - width * .8f) * w, h * 1.05f)
                        cubicTo((x - width) * w, (top + .35f) * h, (x + width * .1f) * w, (top + .2f) * h, x * w, top * h)
                        close()
                    }
                    drawPath(path, color, alpha = alpha)
                }
                drawCircle(p.shape, w * .6f, Offset(w * .9f, h * .08f), alpha = .7f)
                tongue(.2f, .42f, .45f, p.shape, 1f)
                tongue(.72f, .55f, .4f, p.heat, .28f)
                tongue(.45f, .72f, .35f, p.accent, .3f)
            }
            Scene.BUBBLES -> {
                listOf(
                    Triple(.1f, .08f, .5f), Triple(.92f, .28f, .36f), Triple(.25f, .55f, .28f),
                    Triple(.82f, .76f, .55f), Triple(.08f, .92f, .34f),
                ).forEachIndexed { i, (x, y, r) ->
                    drawCircle(if (i % 2 == 0) p.shape else p.accent, w * r, Offset(w * x, h * y), alpha = if (i % 2 == 0) .9f else .14f)
                }
            }
        }
    }
}
