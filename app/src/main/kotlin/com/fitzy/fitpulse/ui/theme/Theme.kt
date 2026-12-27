package com.fitzy.fitpulse.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.fitzy.fitpulse.R

val Obsidian = Color(0xFF0B0E14)
val Tile = Color(0xFF151A23)
val TileHigh = Color(0xFF1E2531)
val Emerald = Color(0xFF10B981)
val Azure = Color(0xFF00F2FE)
val Amber = Color(0xFFF59E0B)
val Ink = Color(0xFFE6EDF3)
val Muted = Color(0xFF93A1B3)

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

private val scheme = darkColorScheme(
    primary = Emerald, onPrimary = Obsidian, primaryContainer = Color(0xFF0E3B2E), onPrimaryContainer = Ink,
    secondary = Azure, onSecondary = Obsidian, secondaryContainer = TileHigh, onSecondaryContainer = Ink,
    tertiary = Amber, onTertiary = Obsidian,
    background = Obsidian, onBackground = Ink, surface = Obsidian, onSurface = Ink,
    surfaceVariant = TileHigh, onSurfaceVariant = Muted,
    surfaceContainerLowest = Obsidian, surfaceContainerLow = Tile, surfaceContainer = Tile,
    surfaceContainerHigh = TileHigh, surfaceContainerHighest = TileHigh, outline = Color(0xFF3A4556),
)

@Composable
fun FitPulseTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = scheme, typography = type, content = content)
