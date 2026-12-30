package com.fitzy.fitpulse.feature.water

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.Stat
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Azure
import com.fitzy.fitpulse.ui.theme.TileHigh
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.roundToInt

@Composable
fun WaterScreen(state: UiState, onAdd: (Int) -> Unit, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val goal = state.waterGoal
    var custom by rememberSaveable { mutableStateOf("") }
    Page("Water", modifier) {
        Bento {
            Stat("Today", "${state.waterMl} mL", goal?.let { "goal $it mL" } ?: "Log a weight on Body to set a goal", Azure)
            Wave(goal?.let { (state.waterMl / it.toFloat()).coerceIn(0f, 1f) } ?: 0f)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(250, 500, 750).forEach { ml -> Button({ onAdd(ml) }, Modifier.weight(1f)) { Text("+$ml mL") } }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Field("Custom amount (mL)", custom, { custom = it }) }
            OutlinedButton(
                { custom.number()?.let { onAdd(it.roundToInt()) }; custom = "" },
                enabled = (custom.number() ?: 0.0) in 1.0..5000.0,
            ) { Text("Add") }
        }
        TextButton(onUndo, enabled = state.waterMl > 0) { Text("Undo last drink") }
    }
}

@Composable
private fun Wave(fill: Float) {
    val level by animateFloatAsState(fill, tween(800), label = "level")
    val phase by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, (2 * PI).toFloat(), infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Restart), label = "phase",
    )
    Canvas(
        Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(16.dp))
            .semantics { contentDescription = "${(fill * 100).roundToInt()} percent of water goal" },
    ) {
        drawRect(TileHigh)
        if (level <= 0f) return@Canvas
        val top = size.height * (1 - level)
        val amplitude = 8.dp.toPx()
        val path = Path().apply {
            moveTo(0f, size.height)
            var x = 0f
            while (x <= size.width + 8f) {
                lineTo(x, top + amplitude * sin(phase + x / size.width * 2 * PI.toFloat() * 1.5f))
                x += 8f
            }
            lineTo(size.width, size.height)
            close()
        }
        drawPath(path, Azure, alpha = 0.8f)
    }
}
