package com.fitzy.fitpulse

import android.app.Application
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import com.fitzy.fitpulse.core.database.ExerciseEntity
import com.fitzy.fitpulse.core.database.WeightEntity
import com.fitzy.fitpulse.core.database.seedEntities
import com.fitzy.fitpulse.core.healthconnect.HealthSnapshot
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.feature.exercise.DemoFigure
import com.fitzy.fitpulse.feature.exercise.ExerciseScreen
import com.fitzy.fitpulse.feature.exercise.demos
import com.fitzy.fitpulse.feature.exercise.Figure
import androidx.compose.foundation.layout.size
import com.fitzy.fitpulse.domain.MealEstimate
import com.fitzy.fitpulse.feature.nutrition.NutritionScreen
import com.fitzy.fitpulse.feature.nutrition.Review
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.feature.settings.SettingsScreen
import com.fitzy.fitpulse.feature.today.TodayScreen
import com.fitzy.fitpulse.feature.water.WaterScreen
import com.fitzy.fitpulse.feature.trends.TrendsScreen
import com.fitzy.fitpulse.feature.setup.SetupScreen
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.core.database.WaterEntity
import com.fitzy.fitpulse.domain.Sex
import com.fitzy.fitpulse.ui.Backdrop
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.core.database.HabitEntity
import com.fitzy.fitpulse.feature.today.SunCard
import com.fitzy.fitpulse.feature.today.HabitsCard
import com.fitzy.fitpulse.ui.LocalHaze
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import androidx.compose.runtime.CompositionLocalProvider
import com.fitzy.fitpulse.ui.theme.Palette
import com.fitzy.fitpulse.ui.theme.palette
import androidx.compose.foundation.layout.Box
import com.fitzy.fitpulse.ui.theme.FitPulseTheme
import com.github.takahirom.roborazzi.captureRoboImage
import java.time.Instant
import java.time.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Text

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp-xhdpi")
class ScreenshotTest {
    @get:Rule val compose = createComposeRule()

    private val today = LocalDate.now().toEpochDay()
    private val state = UiState(
        settings = Settings(uvMax = 6.0, uvDay = LocalDate.now().toEpochDay(), city = "Perth, Australia", heightCm = 178.0, ageYears = 34, targetKg = 80.0, sex = Sex.MALE, onboarded = true),
        exercises = seedEntities(),
        weights = listOf(20L to 88.4, 14L to 87.1, 9L to 86.6, 4L to 85.2, 0L to 84.7).map { WeightEntity(today - it.first, it.second) },
        water = listOf(WaterEntity(ml = 1500, atMillis = System.currentTimeMillis())),
        meals = listOf(MealEntity(1, "Chicken salad", 420, 18.5, 42.0, 14.2, System.currentTimeMillis())),
        steps = (0L..6L).associate { today - it to 4000 + it * 700 },
        health = HealthSnapshot(true, true, 6412, 320.0, 72, 20, 100, Instant.now(), 410, 58),
    )

    private fun shot(name: String, content: @Composable () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            FitPulseTheme {
                val haze = rememberHazeState()
                Box {
                    Backdrop(Modifier.hazeSource(haze))
                    CompositionLocalProvider(LocalHaze provides haze) { content() }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1500)
        compose.onRoot().captureRoboImage("build/screenshots/$name.png")
    }

    @Test fun today() = shot("today") { TodayScreen(state, {}, {}) }
    @Test fun daily() = shot("daily") {
        Page("Daily") {
            val logged = state.copy(settings = state.settings.copy(sunStartedAt = System.currentTimeMillis() - 245_000), habits = listOf(HabitEntity(today, "sun", 5), HabitEntity(today, "produce", 3)))
            SunCard(logged, { _, _ -> }, {})
            HabitsCard(logged, { _, _ -> })
        }
    }
    @Test fun water() = shot("water") { WaterScreen(state, {}, {}) }
    @Test fun body() = shot("body") { TrendsScreen(state, {}, {}) }
    @Test fun settings() = shot("settings") { SettingsScreen(state, {}, {}, {}) }
    @Test fun move() = shot("move") {
        ExerciseScreen(listOf(ExerciseEntity("Lunges", isFavorite = true)) + seedEntities().take(6), { _, _ -> }, { _, _ -> })
    }
    @Test fun demos() = shot("demos") {
        Column {
            demos.entries.chunked(3).forEach { row ->
                Row { row.forEach { (name, demo) -> Column(Modifier.width(137.dp)) { Text(name, maxLines = 1); DemoFigure(name, demo) } } }
            }
        }
    }
    @Test fun review() = shot("review") {
        Page("Check meal") { Review(MealEstimate("Chicken salad", 420, 18.5, 42.0, 14.2, 350.0, 0.9), { _, _ -> }, {}) }
    }
    @Config(sdk = [35], application = SmokeApp::class, qualifiers = "w411dp-h891dp-xhdpi")
    @Test fun food() = shot("food") { NutritionScreen(state) }
    @Test fun setup() = shot("setup") { SetupScreen(UiState(loaded = true), {}, {}, {}) }
    @Test fun todayFrost() = themed(Palette.FROST)
    private fun themed(p: Palette) {
        palette = p
        shot("today-${p.name.lowercase()}") { TodayScreen(state, {}, {}) }
        palette = Palette.OBSIDIAN
    }
    @Test fun todaySlate() = themed(Palette.SLATE)
    @Test fun todayNeon() = themed(Palette.NEON)
    @Test fun todayEmber() = themed(Palette.EMBER)
    @Test fun todayEmpty() = shot("today-empty") { TodayScreen(UiState(), {}, {}) }
    @Test fun detail() {
        compose.setContent { FitPulseTheme { Surface { ExerciseScreen(seedEntities(), { _, _ -> }, { _, _ -> }) } } }
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Bodyweight Squats"))
        compose.onNodeWithText("Bodyweight Squats").performClick()
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(500)
        compose.onRoot().captureRoboImage("build/screenshots/detail.png")
    }
    @Test fun filmstrip() {
        compose.setContent {
            FitPulseTheme {
                Surface(color = com.fitzy.fitpulse.ui.theme.Tile) {
                    Row {
                        demos.entries.drop(15).chunked(12).forEach { half ->
                            Column(Modifier.width(205.dp)) {
                                half.forEach { (name, demo) ->
                                    Text(name, maxLines = 1)
                                    Row { listOf(0f, 0.5f).forEach { Figure(demo, { it }, it > 0f, Modifier.size(100.dp, 90.dp)) } }
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage("build/screenshots/filmstrip.png")
    }
}
