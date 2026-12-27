package com.fitzy.fitpulse.feature.today

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.Tab
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.Stat
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Muted
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(state: UiState, onSettings: () -> Unit, onOpen: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val health = state.health
    Page("Today", modifier) {
        OutlinedButton(onSettings) { Text("Settings and Health Connect") }
        Bento {
            Stat("Net calories", state.netKcal?.roundToInt()?.toString() ?: "No data", "eaten - active - full-day BMR (estimate)", Emerald)
            if (state.netKcal == null) {
                Text(
                    if (state.bmrKcal == null) "Add your height, age and weight." else "No active calorie data from Health Connect.",
                    color = Muted,
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bento(Modifier.weight(1f).clickable { onOpen(Tab.FOOD) }) { Stat("Eaten", "${state.eatenKcal}", "kcal") }
            Bento(Modifier.weight(1f)) { Stat("Active", health.activeKcal?.roundToInt()?.toString() ?: "-", if (health.activeKcal == null) "no data" else "kcal") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bento(Modifier.weight(1f)) { Stat("Steps", health.steps?.toString() ?: "-", if (health.steps == null) "no data" else "today") }
            Bento(Modifier.weight(1f)) { Stat("Heart rate", health.heartRate?.toString() ?: "-", if (health.heartRate == null) "no data" else "bpm") }
        }
        Bento(Modifier.fillMaxWidth().clickable { onOpen(Tab.WATER) }) {
            val goal = state.waterGoal
            Stat("Water", "${state.waterMl}", goal?.let { "of $it mL" } ?: "mL (log a weight to set a goal)", Azure)
            if (goal != null) {
                LinearProgressIndicator({ (state.waterMl / goal.toFloat()).coerceIn(0f, 1f) }, Modifier.fillMaxWidth(), color = Azure)
            }
        }
        val sync = health.lastSync?.let { DateTimeFormatter.ofPattern("HH:mm").format(it.atZone(ZoneId.systemDefault())) }
        Text(
            when {
                !health.available -> "Health Connect is not available on this phone."
                !health.granted -> "Health Connect access is not granted."
                sync == null -> "Health Connect has no steps today. Open Mi Fitness to sync the band."
                else -> "Latest step data: $sync"
            },
            style = MaterialTheme.typography.bodySmall,
            color = Muted,
        )
    }
}
