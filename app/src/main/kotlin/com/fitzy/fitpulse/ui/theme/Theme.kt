package com.fitzy.fitpulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.fitzy.fitpulse.R

enum class Palette(
    val label: String,
    val background: Color, val ink: Color, val muted: Color,
    val accent: Color, val water: Color, val heat: Color, val onAccent: Color,
    /** Solid fill behind dialogs and fields, the frosted panel tint, its edge, and the backdrop shapes. */
    val tile: Color, val glass: Color, val edge: Color, val shape: Color,
    val light: Boolean = false,
) {
    SLATE(
        "Slate Glass", Color(0xFF0F172A), Color(0xFFE8EEF7), Color(0xFFA3B1C6),
        Color(0xFF10B981), Color(0xFF00F2FE), Color(0xFFF59E0B), Color(0xFF04150F),
        Color(0xFF1B2540), Color(0x14FFFFFF), Color(0x24FFFFFF), Color(0xFF1E3A5F),
    ),
    OBSIDIAN(
        "Obsidian", Color(0xFF07090E), Color(0xFFE8EEF7), Color(0xFF98A4B8),
        Color(0xFF10B981), Color(0xFF00F2FE), Color(0xFFF59E0B), Color(0xFF04150F),
        Color(0xFF151A23), Color(0x0FFFFFFF), Color(0x1FFFFFFF), Color(0xFF0D3B33),
    ),
    EMBER(
        "Ember", Color(0xFF171310), Color(0xFFF6EFE7), Color(0xFFB9AB9C),
        Color(0xFFF59E0B), Color(0xFF5ED0C5), Color(0xFFF0764A), Color(0xFF1C1100),
        Color(0xFF261F1A), Color(0x14FFFFFF), Color(0x24FFFFFF), Color(0xFF4A2A12),
    ),
    FROST(
        "Frost Light", Color(0xFFE7EEF4), Color(0xFF0D1B2A), Color(0xFF475A70),
        Color(0xFF047857), Color(0xFF0369A1), Color(0xFFB45309), Color(0xFFFFFFFF),
        Color(0xFFFFFFFF), Color(0x8CFFFFFF), Color(0xE6FFFFFF), Color(0xFFBFD9D2), light = true,
    ),
}

/** Snapshot state, so screens and canvases redraw when the user picks another theme. */
var palette by mutableStateOf(Palette.SLATE)

val Tile get() = palette.tile
val TileHigh get() = palette.edge
val Emerald get() = palette.accent
val Azure get() = palette.water
val Amber get() = palette.heat
val Ink get() = palette.ink
val Muted get() = palette.muted

private fun variable(res: Int) = FontFamily(
    listOf(400, 600, 700).map {
        Font(res, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

private val outfit = variable(R.font.outfit)
private val mono = variable(R.font.jetbrains_mono)

/** Large figures such as calories and water. */
val Metric = TextStyle(fontFamily = mono, fontWeight = FontWeight.SemiBold)

private fun TextStyle.ui() = copy(fontFamily = outfit)

private val type = Typography().run {
    copy(
        headlineMedium = headlineMedium.ui(), headlineSmall = headlineSmall.ui(),
        titleLarge = titleLarge.ui(), titleMedium = titleMedium.ui(), titleSmall = titleSmall.ui(),
        bodyLarge = bodyLarge.ui(), bodyMedium = bodyMedium.ui(), bodySmall = bodySmall.ui(),
        labelLarge = labelLarge.ui(), labelMedium = labelMedium.ui(), labelSmall = labelSmall.ui(),
    )
}

private fun scheme(p: Palette) = (if (p.light) lightColorScheme() else darkColorScheme()).copy(
    primary = p.accent, onPrimary = p.onAccent, primaryContainer = p.shape, onPrimaryContainer = p.ink,
    secondary = p.water, onSecondary = p.background, secondaryContainer = p.shape, onSecondaryContainer = p.ink,
    tertiary = p.heat, onTertiary = p.background,
    background = p.background, onBackground = p.ink, surface = p.background, onSurface = p.ink,
    surfaceVariant = p.tile, onSurfaceVariant = p.muted,
    surfaceContainerLowest = p.background, surfaceContainerLow = p.tile, surfaceContainer = p.tile,
    surfaceContainerHigh = p.tile, surfaceContainerHighest = p.tile, outline = p.muted, outlineVariant = p.edge,
)

@Composable
fun FitPulseTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme(palette), typography = type, content = content)
