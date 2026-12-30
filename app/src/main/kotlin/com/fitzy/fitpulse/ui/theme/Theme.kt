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

private fun variable(res: Int) = FontFamily(
    listOf(400, 500, 600, 700, 800).map {
        Font(res, FontWeight(it), variationSettings = FontVariation.Settings(FontVariation.weight(it)))
    },
)

private fun pair(a: Int, aw: FontWeight, b: Int, bw: FontWeight) = FontFamily(Font(a, aw), Font(b, bw))

private val grotesk = pair(R.font.spacegrotesk_medium, FontWeight.Medium, R.font.spacegrotesk_bold, FontWeight.Bold)
private val inter = pair(R.font.inter_regular, FontWeight.Normal, R.font.inter_semibold, FontWeight.SemiBold)
private val jetbrains = pair(R.font.jetbrains_medium, FontWeight.Medium, R.font.jetbrains_bold, FontWeight.Bold)

private val bricolage = variable(R.font.bricolage)
private val figtree = variable(R.font.figtree)
private val fraunces = variable(R.font.fraunces)
private val urbanist = variable(R.font.urbanist)
private val nunito = variable(R.font.nunito)

/** What is drawn behind the panels. */
enum class Scene { PULSE, RINGS, EMBERS, BUBBLES }

/** A theme is colours, a pair of typefaces, a corner radius and a backdrop. */
enum class Palette(
    val label: String,
    val background: Color, val ink: Color, val muted: Color,
    val accent: Color, val water: Color, val heat: Color, val onAccent: Color,
    /** Solid fill behind dialogs, the frosted panel tint, its edge, and the backdrop shapes. */
    val tile: Color, val glass: Color, val edge: Color, val shape: Color,
    val display: FontFamily, val body: FontFamily,
    val radius: Int, val scene: Scene,
    val light: Boolean = false,
    /** Typeface for large figures. */
    val figures: FontFamily = display,
) {
    OBSIDIAN(
        "Obsidian", Color(0xFF0B0E14), Color(0xFFF1F5F9), Color(0xFF9AA7B8),
        Color(0xFF10B981), Color(0xFF00F2FE), Color(0xFFF59E0B), Color(0xFF03140E),
        Color(0xFF141A24), Color(0x0DFFFFFF), Color(0x1FFFFFFF), Color(0xFF111827),
        grotesk, inter, 16, Scene.PULSE, figures = jetbrains,
    ),
    SLATE(
        "Slate Glass", Color(0xFF0F172A), Color(0xFFEEF2FA), Color(0xFFA9B6CC),
        Color(0xFF10B981), Color(0xFF00F2FE), Color(0xFFF59E0B), Color(0xFF04150F),
        Color(0xFF1B2540), Color(0x14FFFFFF), Color(0x24FFFFFF), Color(0xFF1E3A5F),
        bricolage, figtree, 28, Scene.PULSE,
    ),
    NEON(
        "Neon Pulse", Color(0xFF02060A), Color(0xFFEAFBFF), Color(0xFF8FB3BD),
        Color(0xFF1CFF9A), Color(0xFF00F2FE), Color(0xFFFFC857), Color(0xFF02140C),
        Color(0xFF0A1A20), Color(0x0FCFFFFF), Color(0x3300F2FE), Color(0xFF063A40),
        urbanist, urbanist, 32, Scene.RINGS,
    ),
    EMBER(
        "Ember", Color(0xFF1A1210), Color(0xFFFBEFE4), Color(0xFFC3AC9A),
        Color(0xFFFF9E45), Color(0xFF6FD6C8), Color(0xFFFF6B4A), Color(0xFF241000),
        Color(0xFF2A1D18), Color(0x17FFE2CC), Color(0x26FFD2AD), Color(0xFF52230F),
        fraunces, figtree, 16, Scene.EMBERS,
    ),
    FROST(
        "Frost", Color(0xFFEAF1F7), Color(0xFF12213A), Color(0xFF4A5C78),
        Color(0xFF047857), Color(0xFF0369A1), Color(0xFFB45309), Color(0xFFFFFFFF),
        Color(0xFFFFFFFF), Color(0x99FFFFFF), Color(0xF2FFFFFF), Color(0xFFC3DCEB),
        nunito, nunito, 36, Scene.BUBBLES, light = true,
    );

    companion object {
        /** Saved names from older versions fall back to the closest theme. */
        fun of(name: String) = entries.firstOrNull { it.name == name } ?: OBSIDIAN
    }
}

/** Snapshot state, so screens and canvases redraw when the user picks another theme. */
var palette by mutableStateOf(Palette.OBSIDIAN)

val Tile get() = palette.tile
val TileHigh get() = palette.edge
val Emerald get() = palette.accent
val Azure get() = palette.water
val Amber get() = palette.heat
val Ink get() = palette.ink
val Muted get() = palette.muted

/** Large figures such as calories and water. Equal-width digits keep them steady while counting. */
val Metric get() = TextStyle(fontFamily = palette.figures, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")

private fun type(p: Palette) = Typography().run {
    fun TextStyle.head() = copy(fontFamily = p.display, fontWeight = FontWeight.Bold)
    fun TextStyle.body() = copy(fontFamily = p.body)
    copy(
        headlineMedium = headlineMedium.head(), headlineSmall = headlineSmall.head(),
        titleLarge = titleLarge.head(), titleMedium = titleMedium.copy(fontFamily = p.body, fontWeight = FontWeight.SemiBold),
        titleSmall = titleSmall.body(), bodyLarge = bodyLarge.body(), bodyMedium = bodyMedium.body(), bodySmall = bodySmall.body(),
        labelLarge = labelLarge.copy(fontFamily = p.body, fontWeight = FontWeight.SemiBold),
        labelMedium = labelMedium.body(), labelSmall = labelSmall.body(),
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
    MaterialTheme(colorScheme = scheme(palette), typography = type(palette), content = content)
