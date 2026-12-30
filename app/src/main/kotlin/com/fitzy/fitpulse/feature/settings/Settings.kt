package com.fitzy.fitpulse.feature.settings

import android.Manifest
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.core.diag.Diag
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.domain.MOVE_MINUTES
import com.fitzy.fitpulse.domain.Pace
import com.fitzy.fitpulse.domain.Sex
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Choices
import com.fitzy.fitpulse.domain.Skin
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Amber
import com.fitzy.fitpulse.ui.theme.Muted
import com.fitzy.fitpulse.ui.theme.Palette
import java.time.LocalDate

private const val PRIVACY =
    "FitPulse stores your weight, meals, water, workouts and settings on this phone only. It reads steps, active " +
        "calories, heart rate, sleep and exercise sessions from Health Connect and does not write or upload them. If you " +
        "allow cloud analysis, meal photos are sent to Google's Gemini API with your own key. Barcode lookup sends the " +
        "barcode number to Open Food Facts. An error log is kept only if you turn diagnostics on. A backup file goes only where you save it and is not encrypted. There are no " +
        "ads or analytics of our own. Figures are estimates, not medical advice. Uninstalling the app deletes its data."

private fun Double?.text() = this?.toString()?.removeSuffix(".0").orEmpty()

/** Profile form state, shared by first-run setup and Settings. */
class Profile(s: Settings) {
    var height by mutableStateOf(s.heightCm.text())
    var age by mutableStateOf(s.ageYears?.toString().orEmpty())
    var target by mutableStateOf(s.targetKg.text())
    var budget by mutableStateOf(s.budgetKcal?.toString().orEmpty())
    var sex by mutableStateOf(s.sex)
    var pace by mutableStateOf(s.pace)
    var error by mutableStateOf<String?>(null)

    /** The settings with this form applied, or null with [error] set when a value is out of range. */
    fun apply(to: Settings): Settings? {
        fun read(text: String, name: String, range: ClosedFloatingPointRange<Double>): Double? {
            if (text.isBlank()) return null
            val value = text.number()
            if (value == null || value !in range) {
                error = "$name must be between ${range.start.toInt()} and ${range.endInclusive.toInt()}."
            }
            return value
        }
        error = null
        val cm = read(height, "Height", 80.0..250.0)
        val years = read(age, "Age", 13.0..120.0)
        val kg = read(target, "Target weight", 20.0..400.0)
        val kcal = read(budget, "Calorie budget", 1200.0..6000.0)
        if (error != null) return null
        return to.copy(heightCm = cm, ageYears = years?.toInt(), targetKg = kg, budgetKcal = kcal?.toInt(), sex = sex, pace = pace)
    }
}

@Composable
fun rememberProfile(s: Settings) = remember(s.heightCm, s.ageYears, s.targetKg, s.budgetKcal, s.sex, s.pace) { Profile(s) }

@Composable
fun ProfileFields(p: Profile) {
    Field("Height (cm)", p.height, { p.height = it })
    Field("Age (years)", p.age, { p.age = it })
    Text("Sex, used for the BMR formula", color = Muted)
    Choices(Sex.entries, p.sex, { it.name.lowercase().replaceFirstChar(Char::uppercase) }) { p.sex = it }
    Text("Weight goal", color = Muted)
    Choices(Pace.entries, p.pace, { it.label }) { p.pace = it }
    Field("Target weight (kg)", p.target, { p.target = it })
    Field("Own daily calorie budget (optional)", p.budget, { p.budget = it })
}

@Composable
fun SettingsScreen(
    state: UiState,
    onSave: (Settings) -> Unit,
    onKey: (String) -> Unit,
    onHealth: () -> Unit,
    modifier: Modifier = Modifier,
    notice: String? = null,
    onExport: (Uri) -> Unit = {},
    onRestore: (Uri) -> Unit = {},
    onCity: (String) -> Unit = {},
    onDiagnostics: (Boolean) -> Unit = {},
    onReport: (Uri) -> Unit = {},
) {
    val s = state.settings
    val profile = rememberProfile(s)
    var model by remember(s.model) { mutableStateOf(s.model) }
    var key by remember { mutableStateOf("") }
    var minutes by rememberSaveable(s.moveMinutes) { mutableStateOf(s.moveMinutes.toString()) }
    var city by rememberSaveable { mutableStateOf("") }
    var restore by remember { mutableStateOf<Uri?>(null) }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { it?.let(onExport) }
    var diagnostics by remember { mutableStateOf(Diag.enabled) }
    val report = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { it?.let(onReport) }
    val open = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { restore = it }
    val notifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    fun askToNotify() {
        if (Build.VERSION.SDK_INT >= 33) notifications.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    restore?.let { uri ->
        AlertDialog(
            onDismissRequest = { restore = null },
            title = { Text("Replace your logs?") },
            text = { Text("Restoring replaces the meals, weights, water and workouts on this phone with the backup's.") },
            confirmButton = { TextButton({ onRestore(uri); restore = null }) { Text("Replace") } },
            dismissButton = { TextButton({ restore = null }) { Text("Cancel") } },
        )
    }
    Page("Settings", modifier) {
        Bento {
            Text("Movement reminder", style = MaterialTheme.typography.titleLarge)
            Toggle("Remind me to stand up and exercise", s.sedentaryAlerts) {
                if (it) askToNotify()
                onSave(s.copy(sedentaryAlerts = it))
            }
            if (s.sedentaryAlerts) {
                Choices(listOf(30, 45, 60, 90), s.moveMinutes, { "$it min" }) { onSave(s.copy(moveMinutes = it)) }
                val wanted = minutes.toIntOrNull()?.takeIf { it in MOVE_MINUTES }
                Field("Every (minutes, ${MOVE_MINUTES.first} to ${MOVE_MINUTES.last})", minutes, { minutes = it })
                OutlinedButton({ onSave(s.copy(moveMinutes = wanted!!)) }, enabled = wanted != null && wanted != s.moveMinutes) {
                    Text("Set interval")
                }
                Text("Skipped if you have already been walking. Quiet from 22:00 to 07:00. Android may deliver it a few minutes late.", color = Muted)
            }
        }
        Bento {
            Text("Water", style = MaterialTheme.typography.titleLarge)
            Toggle("Water reminders when behind pace", s.waterReminders) {
                if (it) askToNotify()
                onSave(s.copy(waterReminders = it))
            }
        }
        Bento {
            Text("Evening reminder", style = MaterialTheme.typography.titleLarge)
            Toggle("Remind me about unfinished goals", s.eveningReminder) {
                if (it) askToNotify()
                onSave(s.copy(eveningReminder = it))
            }
            if (s.eveningReminder) {
                Choices(listOf(17, 18, 19, 20, 21), s.eveningHour, { "$it:00" }) { onSave(s.copy(eveningHour = it)) }
                Text("Once a day, only if something is left. Android may deliver it a few minutes late.", color = Muted)
            }
        }
        Bento {
            Text("Sunlight", style = MaterialTheme.typography.titleLarge)
            Text("Your skin", color = Muted)
            Choices(Skin.entries, s.skin, { it.label }) { onSave(s.copy(skin = it)) }
            Toggle("Usually only face, hands and forearms showing", s.covered) { onSave(s.copy(covered = it)) }
            Text("UV today", color = Muted)
            val uv = state.uvToday
            Choices(listOf(false, true), uv?.takeIf { s.city == null }?.let { it >= 3 }, { if (it) "3 or more" else "Below 3" }) {
                onSave(s.copy(city = null, latitude = null, longitude = null, uvMax = if (it) 5.0 else 2.0, uvDay = state.today))
            }
            Field("Or your city, for an automatic daily forecast", city, { city = it }, numeric = false)
            OutlinedButton({ onCity(city) }, enabled = city.isNotBlank()) { Text("Get UV forecast") }
            if (state.uvLabel.isNotEmpty()) Text(state.uvLabel)
            notice?.takeIf { "UV" in it }?.let { Text(it, color = Amber) }
            Text(
                "Only the city name and its coordinates are sent to Open-Meteo, once a day. Forecast data by Open-Meteo.com (CC BY 4.0). " +
                    "Targets follow Australian sun exposure advice and are estimates, not medical advice.",
                style = MaterialTheme.typography.bodySmall, color = Muted,
            )
        }
        Bento {
            Text("Theme", style = MaterialTheme.typography.titleLarge)
            Choices(Palette.entries, Palette.of(s.theme), { it.label }) { onSave(s.copy(theme = it.name)) }
        }
        Bento {
            Text("Profile", style = MaterialTheme.typography.titleLarge)
            ProfileFields(profile)
            profile.error?.let { Text(it, color = Amber) }
            Button({ profile.apply(s)?.let(onSave) }) { Text("Save profile") }
        }
        Bento {
            Text("Backup", style = MaterialTheme.typography.titleLarge)
            Text("A file with your logs and profile. Your API key is not included.", color = Muted)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button({ export.launch("fitpulse-backup-${LocalDate.now()}.json") }) { Text("Save backup") }
                OutlinedButton({ open.launch(arrayOf("application/json", "text/plain", "application/octet-stream")) }) { Text("Restore") }
            }
            notice?.takeIf { "UV" !in it }?.let { Text(it) }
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
            Text("Used when the phone cannot analyse photos itself. Google's usage limits and charges apply to your key. On the free tier Google may use what you send to improve its products.", color = Muted)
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
            Text("Diagnostics", style = MaterialTheme.typography.titleLarge)
            Toggle("Record errors on this phone", diagnostics) { diagnostics = it; onDiagnostics(it) }
            Text("Off by default. Keys are removed before anything is written. Turning it off deletes the log.", color = Muted)
            OutlinedButton({ report.launch("fitpulse-diagnostics-${LocalDate.now()}.txt") }) { Text("Export diagnostic package") }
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
