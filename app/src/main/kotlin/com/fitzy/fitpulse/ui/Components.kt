package com.fitzy.fitpulse.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitzy.fitpulse.ui.theme.Ink
import com.fitzy.fitpulse.ui.theme.Metric
import com.fitzy.fitpulse.ui.theme.Muted
import com.fitzy.fitpulse.ui.theme.Tile

/** Scrolling page with a title. */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.headlineMedium)
            action()
        }
        content()
    }
}

/** One bento tile. */
@Composable
fun Bento(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(24.dp), color = Tile, contentColor = Ink) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
fun Stat(label: String, value: String, unit: String = "", color: Color = Ink) {
    Text(label, style = MaterialTheme.typography.labelLarge, color = Muted)
    Text(value, style = Metric.copy(fontSize = 28.sp), color = color, maxLines = 1)
    if (unit.isNotEmpty()) Text(unit, style = MaterialTheme.typography.bodySmall, color = Muted)
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, numeric: Boolean = true) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
    )
}

fun String.number(): Double? = replace(',', '.').trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
