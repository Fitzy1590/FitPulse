package com.fitzy.fitpulse.feature.setup

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.feature.settings.ProfileFields
import com.fitzy.fitpulse.feature.settings.rememberProfile
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Muted
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable

/** Shown once. Everything here can be changed later in Settings. */
@Composable
fun SetupScreen(
    state: UiState,
    onSave: (Settings) -> Unit,
    onWeight: (Double) -> Unit,
    onHealth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = rememberProfile(state.settings)
    var weight by rememberSaveable { mutableStateOf("") }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    Page("Set up FitPulse", modifier) {
        Text("These set your calorie budget and water goal.", color = Muted)
        Bento {
            if (state.weightKg == null) Field("Weight (kg)", weight, { weight = it })
            ProfileFields(profile)
        }
        Bento {
            Text("Reminders and band data", color = Muted)
            if (Build.VERSION.SDK_INT >= 33) {
                OutlinedButton({ notifications.launch(Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow notifications") }
            }
            OutlinedButton(onHealth, enabled = state.health.available) { Text("Connect Health Connect") }
        }
        profile.error?.let { Text(it) }
        Button({
            val saved = profile.apply(state.settings) ?: return@Button
            weight.number()?.let(onWeight)
            onSave(saved.copy(onboarded = true))
        }, Modifier.fillMaxWidth()) { Text("Start") }
        TextButton({ onSave(state.settings.copy(onboarded = true)) }) { Text("Skip for now") }
    }
}
