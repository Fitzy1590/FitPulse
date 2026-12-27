package com.fitzy.fitpulse

import androidx.compose.animation.Crossfade
import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.health.connect.client.PermissionController
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fitzy.fitpulse.feature.exercise.ExerciseScreen
import com.fitzy.fitpulse.feature.nutrition.NutritionScreen
import com.fitzy.fitpulse.feature.settings.SettingsScreen
import com.fitzy.fitpulse.feature.today.TodayScreen
import com.fitzy.fitpulse.feature.water.WaterScreen
import com.fitzy.fitpulse.feature.weight.WeightScreen
import com.fitzy.fitpulse.ui.theme.FitPulseTheme

enum class Tab(val label: String, val icon: Int) {
    TODAY("Today", R.drawable.ic_today),
    FOOD("Food", R.drawable.ic_food),
    MOVE("Move", R.drawable.ic_move),
    WATER("Water", R.drawable.ic_water),
    BODY("Body", R.drawable.ic_body),
}

class MainActivity : ComponentActivity() {
    private val viewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        // Health Connect opens the app to read the privacy policy, which lives in settings.
        val rationale = intent?.action.let {
            it == "androidx.health.ACTION_SHOW_PERMISSIONS_RATIONALE" || it == Intent.ACTION_VIEW_PERMISSION_USAGE
        }
        setContent { FitPulseTheme { Root(viewModel, rationale) } }
    }
}

@Composable
private fun Root(viewModel: AppViewModel, startInSettings: Boolean) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(Tab.TODAY) }
    var settings by rememberSaveable { mutableStateOf(startInSettings) }
    val health = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        viewModel.refresh()
    }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose {}
    }
    BackHandler(settings || tab != Tab.TODAY) { if (settings) settings = false else tab = Tab.TODAY }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach {
                    NavigationBarItem(
                        selected = !settings && tab == it,
                        onClick = { tab = it; settings = false },
                        icon = { Icon(painterResource(it.icon), contentDescription = null) },
                        label = { Text(it.label) },
                    )
                }
            }
        },
    ) { insets ->
        val modifier = Modifier.padding(insets).consumeWindowInsets(insets)
        if (settings) {
            SettingsScreen(state, viewModel::save, viewModel::saveKey, {
                val wanted = viewModel.healthPermissions
                if (wanted.isNotEmpty()) health.launch(wanted)
            }, modifier)
        } else {
            Crossfade(tab, label = "tab") { shown -> when (shown) {
                Tab.TODAY -> TodayScreen(state, { settings = true }, { tab = it }, modifier)
                Tab.FOOD -> NutritionScreen(state, viewModel::deleteMeal, modifier)
                Tab.MOVE -> ExerciseScreen(state.exercises, viewModel::favorite, viewModel::ban, modifier)
                Tab.WATER -> WaterScreen(state, viewModel::addWater, viewModel::undoWater, modifier)
                Tab.BODY -> WeightScreen(state, viewModel::logWeight, { settings = true }, modifier)
            } }
        }
    }
}
