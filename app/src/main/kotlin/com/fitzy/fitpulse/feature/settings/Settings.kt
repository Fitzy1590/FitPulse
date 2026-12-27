package com.fitzy.fitpulse.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.domain.Sex
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Muted

private const val PRIVACY =
    "FitPulse stores your weight, meals, water and settings on this phone only. It reads steps, active calories, " +
        "heart rate and exercise sessions from Health Connect and does not write or upload them. If you allow cloud " +
        "analysis, meal photos are sent to Google's Gemini API with your own key. Barcode lookup sends the barcode " +
        "number to Open Food Facts. There are no ads or analytics of our own. Figures are estimates, not medical advice. " +
        "Uninstalling the app deletes its data."

@Composable
fun SettingsScreen(
    state: UiState,
    onSave: (Settings) -> Unit,
    onKey: (String) -> Unit,
    onHealth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val s = state.settings
    var height by remember(s.heightCm) { mutableStateOf(s.heightCm?.toString()?.removeSuffix(".0").orEmpty()) }
    var age by remember(s.ageYears) { mutableStateOf(s.ageYears?.toString().orEmpty()) }
    var target by remember(s.targetKg) { mutableStateOf(s.targetKg?.toString()?.removeSuffix(".0").orEmpty()) }
    var model by remember(s.model) { mutableStateOf(s.model) }
    var key by remember { mutableStateOf("") }
    Page("Settings", modifier) {
        Bento {
            Text("Profile", style = MaterialTheme.typography.titleLarge)
            Field("Height (cm)", height, { height = it })
            Field("Age (years)", age, { age = it })
            Field("Target weight (kg)", target, { target = it })
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Sex.entries.forEach {
                    FilterChip(s.sex == it, { onSave(s.copy(sex = it)) }, { Text(it.name.lowercase().replaceFirstChar(Char::uppercase)) })
                }
            }
            Button({
                onSave(
                    s.copy(
                        heightCm = height.number()?.takeIf { it in 80.0..250.0 },
                        ageYears = age.number()?.toInt()?.takeIf { it in 5..120 },
                        targetKg = target.number()?.takeIf { it in 20.0..400.0 },
                    ),
                )
            }) { Text("Save profile") }
        }
        Bento {
            Text("Health Connect", style = MaterialTheme.typography.titleLarge)
            Text("In Mi Fitness, share your band data with Health Connect, then grant access here.", color = Muted)
            OutlinedButton(onHealth, enabled = state.health.available) {
                Text(if (state.health.granted) "Review access" else "Grant access")
            }
        }
        Bento {
            Text("Cloud food scan", style = MaterialTheme.typography.titleLarge)
            Text("Used when the phone cannot analyse photos itself. Google's usage limits and charges apply to your key.", color = Muted)
            Toggle("Send meal photos to Google", s.cloudConsent) { onSave(s.copy(cloudConsent = it)) }
            Field(if (s.hasKey) "Key saved. Enter a new one to replace it" else "Gemini API key", key, { key = it }, numeric = false)
            Row {
                Button({ onKey(key); key = "" }, enabled = key.isNotBlank()) { Text("Save key") }
                TextButton({ onKey("") }, enabled = s.hasKey) { Text("Remove key") }
            }
            Field("Model", model, { model = it }, numeric = false)
            OutlinedButton({ onSave(s.copy(model = model)) }, enabled = model != s.model) { Text("Save model") }
        }
        Bento {
            Text("Reminders", style = MaterialTheme.typography.titleLarge)
            Toggle("Water reminders", s.waterReminders) { onSave(s.copy(waterReminders = it)) }
            Toggle("Movement nudges", s.sedentaryAlerts) { onSave(s.copy(sedentaryAlerts = it)) }
            Text("Quiet from 22:00 to 07:00. Android may delay reminders.", color = Muted)
        }
        Bento {
            Text("Privacy policy", style = MaterialTheme.typography.titleLarge)
            Text(PRIVACY, color = Muted)
        }
    }
}

@Composable
private fun Toggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f))
        Switch(on, onChange)
    }
}
