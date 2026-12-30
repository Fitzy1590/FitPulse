package com.fitzy.fitpulse.feature.trends

import com.fitzy.fitpulse.domain.PRODUCE_PORTIONS
import com.fitzy.fitpulse.domain.streak
import com.fitzy.fitpulse.domain.waterGoalMl
import com.fitzy.fitpulse.domain.week
import com.fitzy.fitpulse.feature.today.PRODUCE
import com.fitzy.fitpulse.ui.reveal
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.runtime.key
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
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
import com.fitzy.fitpulse.epochDayOf
import com.fitzy.fitpulse.ui.Choices
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.Metric
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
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
fun TrendsScreen(state: UiState, onLog: (Double) -> Unit, onProfile: () -> Unit, modifier: Modifier = Modifier) {
    var input by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(7) }
    val kg = state.weightKg
    val height = state.settings.heightCm
    val target = state.settings.targetKg
    Page("Trends", modifier) {
        ThisWeek(state)
        Choices(listOf(7, 30, 90), days, { "$it days" }) { days = it }
        val span = (state.today - days + 1..state.today).toList()
        val eaten = state.meals.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> day.value.sumOf { it.calories }.toLong() }
        val drunk = state.water.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> day.value.sumOf { it.ml }.toLong() }
        val moved = state.workouts.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> (day.value.sumOf { it.seconds } / 60).toLong() }
        Bars("Calories eaten", span, eaten, "kcal", Emerald)
        Bars("Water", span, drunk, "mL", Azure)
        Bars("Steps", span.takeLast(30), state.steps, "steps", Azure)
        Bars("Workouts", span, moved, "min", Amber)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Bento(Modifier.weight(1f)) { Stat("Weight", kg?.one() ?: "-", "kg") }
            Bento(Modifier.weight(1f)) {
                val value = if (kg != null && height != null) bmi(kg, height) else null
                Stat("BMI", value?.one() ?: "-", value?.let { bmiBand(it).name.lowercase().replaceFirstChar(Char::uppercase) } ?: "no data")
            }
        }
        Bento { Stat("BMR (Mifflin-St Jeor)", state.bmrKcal?.roundToInt()?.toString() ?: "-", "kcal per day, an estimate") }
        if (height == null || state.settings.ageYears == null || state.settings.sex == null) OutlinedButton(onProfile) { Text("Add height, age and sex") }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field("Today's weight (kg)", input, { input = it }) }
            Button({ input.number()?.let(onLog); input = "" }, enabled = (input.number() ?: 0.0) in 20.0..400.0) { Text("Log weight") }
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
private fun ThisWeek(state: UiState) {
    val today = state.today
    val eaten = state.meals.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> day.value.sumOf { it.calories }.toLong() }
    val drunk = state.water.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> day.value.sumOf { it.ml }.toLong() }
    val moved = state.workouts.groupBy { epochDayOf(it.atMillis) }.mapValues { day -> (day.value.sumOf { it.seconds } / 60).toLong() }
    // Base goal without exercise, so an old day is not judged by today's activity.
    val goal = state.weightKg?.let { waterGoalMl(it, 0) }
    val streaks = listOfNotNull(
        goal?.let { g -> "Water" to streak(drunk.filterValues { it >= g }.keys, today) },
        "Fruit and veg" to streak(state.habits.filter { it.habit == PRODUCE && it.amount >= PRODUCE_PORTIONS }.map { it.epochDay }.toSet(), today),
        "Workouts" to streak(moved.keys, today),
    ).filter { it.second > 0 }
    val rows = listOf(
        Triple("Calories", week(eaten, today), "kcal"),
        Triple("Water", week(drunk, today), "mL"),
        Triple("Steps", week(state.steps, today), "steps"),
        Triple("Workouts", week(moved, today), "min"),
    )
    Bento {
        Text("This week", style = MaterialTheme.typography.titleLarge)
        Text("Daily average of days with data, against the week before.", style = MaterialTheme.typography.bodySmall, color = Muted)
        rows.forEach { (label, week, unit) ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f))
                Column(horizontalAlignment = Alignment.End) {
                    Text(week?.let { "${it.average} $unit" } ?: "no data", style = Metric.copy(fontSize = 16.sp))
                    week?.change?.let {
                        Text(if (it == 0) "no change" else "%+d".format(it), style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                }
            }
        }
        streaks.forEach { (label, days) ->
            Text("$label streak: $days ${if (days == 1) "day" else "days"}", color = Emerald)
        }
    }
}

@Composable
private fun Bars(title: String, days: List<Long>, values: Map<Long, Long>, unit: String, color: Color) {
    val shown = days.map { values[it] ?: 0L }
    val logged = shown.filter { it > 0 }
    Bento {
        Text(title, style = MaterialTheme.typography.labelLarge, color = Muted)
        if (logged.isEmpty()) {
            Text("Nothing in the last ${days.size} days.", color = Muted)
            return@Bento
        }
        val average = logged.average().roundToInt()
        Text("$average $unit", style = Metric.copy(fontSize = 24.sp))
        Text("average of days with data, highest ${logged.max()}", style = MaterialTheme.typography.bodySmall, color = Muted)
        Canvas(Modifier.fillMaxWidth().height(72.dp).semantics { contentDescription = "$title, average $average $unit" }) {
            val slot = size.width / shown.size
            val top = logged.max().toFloat()
            shown.forEachIndexed { i, v ->
                val h = size.height * v / top
                drawRoundRect(color, Offset(slot * i + slot * .15f, size.height - h), Size(slot * .7f, h), CornerRadius(slot * .2f))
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
