package com.fitzy.fitpulse.feature.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.sp
import com.fitzy.fitpulse.ui.theme.Metric
import kotlinx.coroutines.delay
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.R
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.domain.ACTIVE_MINUTES
import com.fitzy.fitpulse.domain.PRODUCE_PORTIONS
import com.fitzy.fitpulse.domain.SLEEP_MINUTES
import com.fitzy.fitpulse.domain.STRENGTH_DAYS
import com.fitzy.fitpulse.domain.sunTarget
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Stat
import com.fitzy.fitpulse.ui.theme.Amber
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Muted
import com.fitzy.fitpulse.ui.theme.TileHigh

/** Keys in the habits table. */
const val SUN = "sun"
const val PRODUCE = "produce"
const val STRENGTH = "strength"

@Composable
fun SunCard(state: UiState, onAdd: (String, Int) -> Unit, onSettings: () -> Unit, modifier: Modifier = Modifier,
    onTimer: (Boolean) -> Unit = {},
) {
    val done = state.habit(SUN)
    val started = state.settings.sunStartedAt
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(started) {
        while (started != null) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    val uv = state.uvToday
    Bento(modifier.fillMaxWidth()) {
        if (uv == null) {
            Stat("Sunlight", "$done", "minutes. Set today's UV to get a target.", Amber, R.drawable.ic_sun)
            FilledTonalButton(onSettings) { Text("Set up sun tracking") }
        } else {
            val target = sunTarget(state.settings.skin, uv, state.settings.covered)
            Stat("Sunlight", "$done", "of ${target.minutes} minutes", Amber, R.drawable.ic_sun)
            Bar(done, target.minutes, Amber)
            Text(state.uvLabel, style = MaterialTheme.typography.labelLarge)
            Text(target.advice, style = MaterialTheme.typography.bodySmall, color = Muted)
        }
        if (started == null) {
            Button({ onTimer(true) }, Modifier.fillMaxWidth()) { Text("Start sun timer") }
        } else {
            val seconds = ((now - started) / 1000).coerceAtLeast(0)
            Text("Outside for %d:%02d".format(seconds / 60, seconds % 60), style = Metric.copy(fontSize = 28.sp), color = Amber)
            Button({ onTimer(false) }, Modifier.fillMaxWidth()) { Text("Stop and save") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ onAdd(SUN, 5) }) { Text("+5 min") }
            FilledTonalButton({ onAdd(SUN, 10) }) { Text("+10 min") }
            TextButton({ onAdd(SUN, -5) }, enabled = done > 0) { Text("Undo 5") }
        }
    }
}

@Composable
fun HabitsCard(state: UiState, onAdd: (String, Int) -> Unit, modifier: Modifier = Modifier) {
    Bento(modifier.fillMaxWidth()) {
        Text("Daily goals", style = MaterialTheme.typography.titleLarge)

        val produce = state.habit(PRODUCE)
        Goal(R.drawable.ic_leaf, "Fruit and vegetables", "$produce of $PRODUCE_PORTIONS portions", produce, PRODUCE_PORTIONS, Emerald)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton({ onAdd(PRODUCE, 1) }) { Text("+1 portion") }
            TextButton({ onAdd(PRODUCE, -1) }, enabled = produce > 0) { Text("Undo") }
        }

        val active = state.activeMinutes
        Goal(R.drawable.ic_steps, "Active minutes", "$active of $ACTIVE_MINUTES", active, ACTIVE_MINUTES, Azure)

        val days = state.strengthDays
        val today = state.habit(STRENGTH) > 0
        Goal(R.drawable.ic_strength, "Strength days this week", "$days of $STRENGTH_DAYS", days, STRENGTH_DAYS, Amber)
        FilledTonalButton({ onAdd(STRENGTH, if (today) -1 else 1) }) {
            Text(if (today) "Undo today's strength session" else "I did strength work today")
        }

        val sleep = state.health.sleepMinutes
        Goal(
            R.drawable.ic_sleep, "Sleep",
            sleep?.let { "${it / 60}h ${it % 60}m of 7h" } ?: "no data",
            sleep?.toInt() ?: 0, SLEEP_MINUTES, Emerald,
        )
    }
}

@Composable
private fun Goal(icon: Int, label: String, value: String, done: Int, target: Int, color: Color) {
    Column(Modifier.padding(top = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(icon), contentDescription = null, Modifier.size(20.dp), tint = color)
            Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = Muted)
        }
        Bar(done, target, color)
    }
}

@Composable
private fun Bar(done: Int, target: Int, color: Color) = LinearProgressIndicator(
    progress = { (done / target.toFloat()).coerceIn(0f, 1f) },
    Modifier.fillMaxWidth().height(8.dp), color = color, trackColor = TileHigh, drawStopIndicator = {},
)
