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
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.layout.FlowRow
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
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.TileHigh
import com.fitzy.fitpulse.ui.theme.palette

/** Scrolling page with a title. */
@Composable
fun Page(
    title: String,
    modifier: Modifier = Modifier,
    action: @Composable () -> Unit = {},
    subtitle: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    CompositionLocalProvider(LocalContentColor provides Ink) {
        Column(
            modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            PageTitle(title, subtitle, action)
            content()
        }
    }
}

/** A page for long lists: only the rows on screen are composed and drawn. */
@Composable
fun LazyPage(title: String, modifier: Modifier = Modifier, state: LazyListState, content: LazyListScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides Ink) {
        LazyColumn(
            modifier.fillMaxSize(), state,
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item(key = "title") { PageTitle(title) }
            content()
        }
    }
}

@Composable
private fun PageTitle(title: String, subtitle: String? = null, action: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp, lineHeight = 40.sp))
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = Muted) }
        }
        action()
    }
}

/** One frosted panel. */
@Composable
fun Bento(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides Ink) {
        Column(
            modifier.glass(RoundedCornerShape(palette.radius.dp)).fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp), content = content,
        )
    }
}

/** A row of single-choice chips. */
@Composable
fun <T> Choices(options: List<T>, selected: T?, label: (T) -> String, onPick: (T) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach {
            FilterChip(
                it == selected, { onPick(it) }, { Text(label(it)) },
                shape = CircleShape, border = null,
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = TileHigh, labelColor = Ink,
                    selectedContainerColor = Emerald, selectedLabelColor = palette.onAccent,
                ),
            )
        }
    }
}

@Composable
fun Stat(label: String, value: String, unit: String = "", color: Color = Ink, icon: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (icon != null) Icon(painterResource(icon), contentDescription = null, Modifier.size(18.dp), tint = Emerald)
        Text(label, style = MaterialTheme.typography.labelLarge, color = Muted)
    }
    Text(value, style = Metric.copy(fontSize = 32.sp), color = color, maxLines = 1)
    if (unit.isNotEmpty()) Text(unit, style = MaterialTheme.typography.bodySmall, color = Muted)
}

@Composable
fun Field(label: String, value: String, onChange: (String) -> Unit, numeric: Boolean = true) {
    TextField(
        value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true,
        shape = RoundedCornerShape((palette.radius / 2 + 4).dp),
        colors = TextFieldDefaults.colors(
            focusedContainerColor = TileHigh, unfocusedContainerColor = TileHigh,
            focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
        ),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Decimal else KeyboardType.Text),
    )
}

fun String.number(): Double? = replace(',', '.').trim().toDoubleOrNull()?.takeIf { it.isFinite() && it >= 0 }
