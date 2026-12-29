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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.fitzy.fitpulse.ui.theme.Scene
import androidx.compose.ui.graphics.Shape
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

/** Soft washes of the theme's colours: depth for the frosted panels without any shapes to compete with them. */
@Composable
fun Backdrop(modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize().background(palette.background)) {
        val p = palette
        val w = size.width
        val h = size.height
        fun wash(color: Color, alpha: Float, x: Float, y: Float, radius: Float) {
            val center = Offset(w * x, h * y)
            drawCircle(Brush.radialGradient(listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)), center, w * radius), w * radius, center)
        }
        val strength = if (p.light) .7f else 1f
        wash(p.shape, 1f, .1f, .05f, 1.3f)
        wash(p.accent, .16f * strength, 1f, .38f, 1.0f)
        wash(p.water, .12f * strength, 0f, .72f, 1.1f)
        wash(p.shape, .9f, .9f, .98f, 1.1f)
    }
}
