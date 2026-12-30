package com.fitzy.fitpulse

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitzy.fitpulse.feature.exercise.ExerciseScreen
import com.fitzy.fitpulse.feature.nutrition.NutritionScreen
import com.fitzy.fitpulse.feature.settings.SettingsScreen
import com.fitzy.fitpulse.feature.setup.SetupScreen
import com.fitzy.fitpulse.feature.today.TodayScreen
import com.fitzy.fitpulse.feature.trends.TrendsScreen
import com.fitzy.fitpulse.feature.water.WaterScreen
import com.fitzy.fitpulse.ui.Backdrop
import com.fitzy.fitpulse.ui.LocalHaze
import com.fitzy.fitpulse.ui.glass
import com.fitzy.fitpulse.ui.theme.FitPulseTheme
import com.fitzy.fitpulse.ui.theme.Palette
import com.fitzy.fitpulse.ui.theme.palette
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState

enum class Tab(val label: String, val icon: Int) {
    TODAY("Today", R.drawable.ic_today),
    FOOD("Food", R.drawable.ic_food),
    MOVE("Move", R.drawable.ic_move),
    WATER("Water", R.drawable.ic_water),
    TRENDS("Trends", R.drawable.ic_body),
}

/** Where a notification or widget asked to go. */
data class Target(val tab: Tab, val exercise: String? = null)

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()
    private var target by mutableStateOf<Target?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        if (savedInstanceState == null) target = targetOf(intent)
        // Health Connect opens the app to read the privacy policy, which lives in settings.
        val rationale = intent?.action.let {
            it == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" || it == Intent.ACTION_VIEW_PERMISSION_USAGE
        }
        setContent {
            val state by viewModel.state.collectAsStateWithLifecycle()
            // Read here, not inside SideEffect, so this scope recomposes when the theme changes.
            val saved = if (state.loaded) Palette.of(state.settings.theme) else null
            SideEffect {
                if (saved != null) palette = saved
                WindowCompat.getInsetsController(window, window.decorView).run {
                    isAppearanceLightStatusBars = palette.light
                    isAppearanceLightNavigationBars = palette.light
                }
            }
            FitPulseTheme { Root(viewModel, state, rationale, target) { target = null } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        target = targetOf(intent)
    }

    private fun targetOf(intent: Intent?): Target? {
        val exercise = intent?.getStringExtra(EXTRA_EXERCISE)
        if (exercise != null) return Target(Tab.MOVE, exercise)
        return Tab.entries.firstOrNull { it.name == intent?.getStringExtra(EXTRA_TAB) }?.let(::Target)
    }

    companion object {
        const val EXTRA_EXERCISE = "exercise"
        const val EXTRA_TAB = "tab"
    }
}

@Composable
private fun Root(viewModel: AppViewModel, state: UiState, startInSettings: Boolean, target: Target?, onArrived: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var settings by rememberSaveable { mutableStateOf(startInSettings) }
    var exercise by rememberSaveable { mutableStateOf<String?>(null) }
    val notice by viewModel.notice.collectAsStateWithLifecycle()
    val health = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        viewModel.refresh()
    }
    val grantHealth = {
        val wanted = viewModel.healthPermissions
        if (wanted.isNotEmpty()) health.launch(wanted)
    }
    LaunchedEffect(target) {
        if (target != null) {
            tab = target.tab
            exercise = target.exercise
            settings = false
            onArrived()
        }
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    BackHandler(settings || tab != Tab.TODAY) { if (settings) settings = false else tab = Tab.TODAY }
    val haze = rememberHazeState()
    Box(Modifier.fillMaxSize()) {
        Backdrop(Modifier.hazeSource(haze))
        if (!state.loaded) return@Box
        CompositionLocalProvider(LocalHaze provides haze) {
            val setup = !state.settings.onboarded && !startInSettings
            Scaffold(
                containerColor = Color.Transparent,
                contentColor = palette.ink,
                bottomBar = {
                    if (!setup) {
                        NavigationBar(
                            Modifier.navigationBarsPadding().padding(horizontal = 8.dp, vertical = 8.dp).glass(RoundedCornerShape(32.dp)),
                            containerColor = Color.Transparent,
                            windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                        ) {
                            Tab.entries.forEach {
                                NavigationBarItem(
                                    selected = !settings && tab == it,
                                    onClick = { tab = it; settings = false },
                                    icon = { Icon(painterResource(it.icon), contentDescription = null) },
                                    label = { Text(it.label) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = palette.onAccent, indicatorColor = palette.accent,
                                        selectedTextColor = palette.ink, unselectedIconColor = palette.muted,
                                        unselectedTextColor = palette.muted,
                                    ),
                                )
                            }
                        }
                    }
                },
            ) { insets ->
                val modifier = Modifier.padding(insets).consumeWindowInsets(insets)
                when {
                    setup -> SetupScreen(state, viewModel::save, viewModel::logWeight, grantHealth, modifier)
                    settings -> SettingsScreen(
                        state, viewModel::save, viewModel::saveKey, grantHealth, modifier,
                        notice = notice, onExport = viewModel::export, onRestore = viewModel::restore, onCity = viewModel::setCity,
                        onDiagnostics = viewModel::diagnostics, onReport = viewModel::exportDiagnostics,
                    )
                    else -> Crossfade(tab, label = "tab") { shown ->
                        when (shown) {
                            Tab.TODAY -> TodayScreen(state, { settings = true }, { tab = it }, modifier, viewModel::addWater, viewModel::addHabit) { start ->
                                if (start) viewModel.startSun() else viewModel.stopSun()
                            }
                            Tab.FOOD -> NutritionScreen(state, modifier)
                            Tab.MOVE -> ExerciseScreen(
                                state.exercises, viewModel::favorite, viewModel::ban, modifier,
                                workouts = state.workouts, onWorkout = viewModel::logWorkout,
                                wanted = exercise, onOpened = { exercise = null },
                                weightKg = state.weightKg,
                            )
                            Tab.WATER -> WaterScreen(state, viewModel::addWater, viewModel::undoWater, modifier)
                            Tab.TRENDS -> TrendsScreen(state, viewModel::logWeight, { settings = true }, modifier)
                        }
                    }
                }
            }
        }
    }
}
