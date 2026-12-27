package com.fitzy.fitpulse.feature.weight

import com.fitzy.fitpulse.ui.reveal
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.key
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.core.database.WeightEntity
import com.fitzy.fitpulse.domain.bmi
import com.fitzy.fitpulse.domain.bmiBand
import com.fitzy.fitpulse.domain.weightProgress
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.Stat
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Amber
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Muted
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private fun Double.one() = String.format(Locale.getDefault(), "%.1f", this)

@Composable
fun WeightScreen(state: UiState, onLog: (Double) -> Unit, onProfile: () -> Unit, modifier: Modifier = Modifier) {
    var input by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(30) }
    val kg = state.weightKg
    val height = state.settings.heightCm
    val target = state.settings.targetKg
    Page("Body", modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bento(Modifier.weight(1f)) { Stat("Weight", kg?.one() ?: "-", "kg") }
            Bento(Modifier.weight(1f)) {
                val value = if (kg != null && height != null) bmi(kg, height) else null
                Stat("BMI", value?.one() ?: "-", value?.let { bmiBand(it).name.lowercase().replaceFirstChar(Char::uppercase) } ?: "no data")
            }
        }
        Bento { Stat("BMR (Mifflin-St Jeor)", state.bmrKcal?.roundToInt()?.toString() ?: "-", "kcal per day, an estimate") }
        if (height == null || state.settings.ageYears == null) OutlinedButton(onProfile) { Text("Add height and age") }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field("Today's weight (kg)", input, { input = it }) }
            Button({ input.number()?.let(onLog); input = "" }, enabled = (input.number() ?: 0.0) in 20.0..400.0) { Text("Log weight") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 90).forEach { FilterChip(days == it, { days = it }, { Text("$it days") }) }
        }
        Bento { Chart(state.weights, days, target) }
        if (kg != null && target != null) {
            Bento {
                val progress = weightProgress(state.weights.first().kg, kg, target).toFloat()
                Text("Target ${target.one()} kg: ${(progress * 100).roundToInt()}% of the way")
                LinearProgressIndicator({ progress }, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Chart(all: List<WeightEntity>, days: Int, target: Double?) {
    val today = LocalDate.now().toEpochDay()
    val from = today - days + 1
    val points = all.filter { it.epochDay >= from }
    if (points.isEmpty()) {
        Text("No weights logged in the last $days days.", color = Muted)
        return
    }
    val values = points.map { it.kg } + listOfNotNull(target)
    val low = values.min() - 1
    val high = values.max() + 1
    Text("${high.one()} kg", color = Muted)
    val drawn by key(days) { reveal() }
    Canvas(
        Modifier.fillMaxWidth().height(180.dp)
            .semantics { contentDescription = "Weight from ${points.first().kg.one()} to ${points.last().kg.one()} kilograms" },
    ) {
        fun y(kg: Double) = (size.height * (1 - (kg - low) / (high - low))).toFloat()
        fun at(p: WeightEntity) = Offset(size.width * (p.epochDay - from) / (days - 1f), y(p.kg))
        target?.let {
            drawLine(Amber, Offset(0f, y(it)), Offset(size.width, y(it)), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 12f)))
        }
        clipRect(right = size.width * drawn + 4.dp.toPx(), top = -8.dp.toPx(), bottom = size.height + 8.dp.toPx()) {
            points.zipWithNext { a, b -> drawLine(Emerald, at(a), at(b), 3.dp.toPx()) }
            points.forEach { drawCircle(Emerald, 4.dp.toPx(), at(it)) }
        }
    }
    Text("${low.one()} kg", color = Muted)
    target?.let { Text("Dashed line: target ${it.one()} kg", style = MaterialTheme.typography.bodySmall, color = Amber) }
    val date = DateTimeFormatter.ofPattern("d MMM")
    Row {
        Text(date.format(LocalDate.ofEpochDay(from)), Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Muted)
        Text("Today", style = MaterialTheme.typography.bodySmall, color = Muted)
    }
}
