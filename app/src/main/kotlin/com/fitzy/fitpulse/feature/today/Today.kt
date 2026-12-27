package com.fitzy.fitpulse.feature.today

import com.fitzy.fitpulse.ui.rise
import com.fitzy.fitpulse.ui.reveal
import com.fitzy.fitpulse.ui.countUp
import com.fitzy.fitpulse.ui.PulseLine
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitzy.fitpulse.R
import com.fitzy.fitpulse.Tab
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.Stat
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Metric
import com.fitzy.fitpulse.ui.theme.Muted
import com.fitzy.fitpulse.ui.theme.TileHigh
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

@Composable
fun TodayScreen(state: UiState, onSettings: () -> Unit, onOpen: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val health = state.health
    Page("Today", modifier, action = {
        IconButton(onSettings) { Icon(painterResource(R.drawable.ic_settings), contentDescription = "Settings and Health Connect") }
    }) {
        Bento(Modifier.rise(0)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("Net calories", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge, color = Muted)
                PulseLine(Modifier.size(72.dp, 24.dp))
            }
            val net = state.netKcal?.roundToInt()
            Text(
                if (net != null) "${countUp(net)}" else "No data",
                style = Metric.copy(fontSize = if (net != null) 56.sp else 28.sp),
                color = if (net != null) Emerald else Muted,
                maxLines = 1,
            )
            Text("kcal, estimated against a full day of BMR", style = MaterialTheme.typography.bodySmall, color = Muted)
            if (state.netKcal == null) {
                Text(if (state.bmrKcal == null) "Add your height, age and weight." else "No active calorie data from Health Connect.")
            }
            HorizontalDivider(color = TileHigh)
            // The sum behind the figure above.
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Term("Eaten", "${state.eatenKcal}", Modifier.weight(1f).clickable(onClickLabel = "Open food") { onOpen(Tab.FOOD) })
                Text("−", color = Muted)
                Term("Active", health.activeKcal?.roundToInt()?.toString() ?: "–", Modifier.weight(1f))
                Text("−", color = Muted)
                Term("BMR", state.bmrKcal?.roundToInt()?.toString() ?: "–", Modifier.weight(1f))
            }
        }
        Bento(Modifier.fillMaxWidth().rise(1).clickable(onClickLabel = "Open water") { onOpen(Tab.WATER) }) {
            val goal = state.waterGoal
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Stat("Water", "${countUp(state.waterMl)}", goal?.let { "of $it mL" } ?: "mL. Log a weight to set a goal.", Azure)
                }
                if (goal != null) Ring((state.waterMl / goal.toFloat()).coerceIn(0f, 1f))
            }
        }
        Row(Modifier.rise(2), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Bento(Modifier.weight(1f)) { Stat("Steps", health.steps?.let { countUp(it.toInt()).toString() } ?: "–", if (health.steps == null) "no data" else "today") }
            Bento(Modifier.weight(1f)) { Stat("Heart rate", health.heartRate?.toString() ?: "–", if (health.heartRate == null) "no data" else "bpm, latest") }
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
        if (health.available && !health.granted) TextButton(onSettings) { Text("Grant access in Settings") }
    }
}

@Composable
private fun Term(label: String, value: String, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = Metric.copy(fontSize = 20.sp), textAlign = TextAlign.Center, maxLines = 1)
        Text(label, style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}

/** Decorative: the numbers beside it say the same. */
@Composable
private fun Ring(fill: Float) {
    val shown by animateFloatAsState(fill * reveal(150).value, label = "ring")
    Canvas(Modifier.size(88.dp)) {
        val width = 10.dp.toPx()
        val inset = Offset(width / 2, width / 2)
        val arc = Size(size.width - width, size.height - width)
        drawArc(TileHigh, 0f, 360f, false, inset, arc, style = Stroke(width))
        drawArc(Azure, -90f, 360f * shown, false, inset, arc, style = Stroke(width, cap = StrokeCap.Round))
    }
}
