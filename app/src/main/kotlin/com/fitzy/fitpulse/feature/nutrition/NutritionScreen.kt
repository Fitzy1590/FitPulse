package com.fitzy.fitpulse.feature.nutrition

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.sp
import com.fitzy.fitpulse.R
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Metric
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.ui.text.style.TextAlign
import com.fitzy.fitpulse.epochDayOf
import java.time.LocalDate
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fitzy.fitpulse.UiState
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.domain.MealEstimate
import com.fitzy.fitpulse.domain.scaled
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Field
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.number
import com.fitzy.fitpulse.ui.theme.Muted
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private fun Double.one() = String.format(Locale.US, "%.1f", this)

private val dayFormat = DateTimeFormatter.ofPattern("EEE d MMM")
private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun NutritionScreen(
    state: UiState,
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = viewModel(),
) {
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Keyed, so the screen moves on when the date rolls over.
    var day by rememberSaveable(state.today) { mutableLongStateOf(state.today) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        viewModel.show(if (it) Scan.Camera else Scan.Failed("Camera access was denied. You can still enter meals by hand."))
    }
    BackHandler(scan != Scan.Idle) { viewModel.show(Scan.Idle) }
    when (val current = scan) {
        Scan.Camera -> CameraCapture(
            viewModel::analyse,
            { viewModel.show(Scan.Failed("The camera failed. Try again.")) },
            { viewModel.show(Scan.Idle) },
            modifier,
        )
        Scan.Busy -> Page("Food", modifier) {
            CircularProgressIndicator()
            Text("Analysing your meal")
            TextButton({ viewModel.show(Scan.Idle) }) { Text("Hide") }
        }
        is Scan.Review -> Page(if (current.editing == null) "Check meal" else "Edit meal", modifier) {
            val editing = current.editing
            // A meal added while looking at a past day lands on that day.
            val at = editing?.atMillis ?: atDay(day, state.today)
            val name = editing?.name ?: current.meal?.name
            Review(
                current.meal ?: editing?.estimate(),
                { meal, favorite -> viewModel.save(meal.copy(id = editing?.id ?: 0, atMillis = at), favorite) },
                { viewModel.show(Scan.Idle) },
                favorite = state.foods.any { it.name == name },
                confidence = current.meal?.confidence?.takeIf { it < 1.0 },
                onDelete = editing?.let { { viewModel.delete(it.id) } },
            )
        }
        else -> Page("Food", modifier) {
            if (current is Scan.Failed) Bento { Text(current.message) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton({ day-- }) { Icon(painterResource(R.drawable.ic_prev), contentDescription = "Earlier day") }
                Text(
                    if (day == state.today) "Today" else dayFormat.format(LocalDate.ofEpochDay(day)),
                    Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge,
                )
                IconButton({ day++ }, enabled = day < state.today) { Icon(painterResource(R.drawable.ic_next), contentDescription = "Later day") }
            }
            Button({
                if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                    viewModel.show(Scan.Camera)
                } else {
                    permission.launch(Manifest.permission.CAMERA)
                }
            }, Modifier.fillMaxWidth()) { Text("Scan meal photo") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton({
                    GmsBarcodeScanning.getClient(context).startScan()
                        .addOnSuccessListener { code -> code.rawValue?.let(viewModel::barcode) }
                        .addOnFailureListener { viewModel.show(Scan.Failed("The barcode scanner is not available.")) }
                }, Modifier.weight(1f)) { Text("Barcode") }
                OutlinedButton({ viewModel.show(Scan.Review(null)) }, Modifier.weight(1f)) { Text("Enter by hand") }
            }
            Text("Barcode lookup sends the number to Open Food Facts.", style = MaterialTheme.typography.bodySmall, color = Muted)

            val meals = state.meals.filter { epochDayOf(it.atMillis) == day }
            if (meals.isEmpty()) Text("No meals logged.", color = Muted)
            else Text("${meals.sumOf { it.calories }} kcal in total", color = Muted)
            meals.forEach { meal ->
                Bento(Modifier.clickable(onClickLabel = "Edit meal") { viewModel.show(Scan.Review(null, meal)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(meal.name, style = MaterialTheme.typography.titleMedium)
                            val time = timeFormat.format(Instant.ofEpochMilli(meal.atMillis).atZone(ZoneId.systemDefault()))
                            Text(time + (meal.grams?.let { ", ${it.roundToInt()} g" } ?: ""), style = MaterialTheme.typography.bodySmall, color = Muted)
                        }
                        Text("${meal.calories}", style = Metric.copy(fontSize = 28.sp), color = Emerald)
                        Text(" kcal", style = MaterialTheme.typography.bodySmall, color = Muted)
                    }
                    Text(
                        "Protein ${meal.proteinG.one()} g   Carbs ${meal.carbsG.one()} g   Fat ${meal.fatG.one()} g",
                        style = MaterialTheme.typography.bodySmall, color = Muted,
                    )
                }
            }

            val favorites = state.foods
            val recent = state.meals.map { it.asFood() }.distinctBy { it.name }.filter { r -> favorites.none { it.name == r.name } }.take(5)
            val again = favorites + recent
            if (again.isNotEmpty()) {
                Text("Log again", style = MaterialTheme.typography.titleLarge)
                again.forEach { food ->
                    Bento(Modifier.clickable(onClickLabel = "Log ${food.name}") {
                        viewModel.save(
                            MealEntity(0, food.name, food.calories, food.carbsG, food.proteinG, food.fatG, atDay(day, state.today), food.grams),
                        )
                    }) {
                        Text(food.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${food.calories} kcal" + (food.grams?.let { ", ${it.roundToInt()} g" } ?: "") +
                                if (favorites.any { it.name == food.name }) ". Favourite" else "",
                            color = Muted,
                        )
                    }
                }
            }
        }
    }
}

/** Now for today; midday for a past day. */
private fun atDay(day: Long, today: Long): Long =
    if (day == today) System.currentTimeMillis()
    else LocalDate.ofEpochDay(day).atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

private fun MealEntity.estimate() = MealEstimate(name, calories, carbsG, proteinG, fatG, 0.0, 1.0, grams)

/**
 * Every value is editable before saving. Changing the portion scales whatever is in the fields,
 * including typed corrections. Values that are kept per unit avoid rounding drift.
 */
@Composable
internal fun Review(
    meal: MealEstimate?,
    /** The second value is the new favourite state, or null when the user did not change it. */
    onSave: (MealEntity, Boolean?) -> Unit,
    onCancel: () -> Unit,
    favorite: Boolean = false,
    confidence: Double? = meal?.confidence,
    onDelete: (() -> Unit)? = null,
) {
    val weighed = meal?.grams != null
    var name by rememberSaveable(meal) { mutableStateOf(meal?.name.orEmpty()) }
    var grams by rememberSaveable(meal) { mutableStateOf(meal?.grams?.roundToInt()?.toString().orEmpty()) }
    var factor by rememberSaveable(meal) { mutableDoubleStateOf(1.0) }
    var star by rememberSaveable(meal) { mutableStateOf(favorite) }
    val calories = scaledField(meal, meal?.calories?.toDouble(), factor, whole = true)
    val carbs = scaledField(meal, meal?.carbsG, factor)
    val protein = scaledField(meal, meal?.proteinG, factor)
    val fat = scaledField(meal, meal?.fatG, factor)
    fun portion(next: Double) {
        factor = next
        listOf(calories, carbs, protein, fat).forEach { it.rescale(next) }
    }

    if (confidence != null) Text("Estimate, confidence ${(confidence * 100).roundToInt()}%", color = Muted)
    if (weighed) {
        Field("Amount (g)", grams, { text ->
            grams = text
            text.number()?.takeIf { it in 1.0..5000.0 }?.let { portion(it / meal!!.grams!!) }
        })
    } else if (meal != null) {
        Text("Portion ${factor.one()}x")
        val slider = rememberSliderState(value = factor.toFloat(), trackRange = 0.5f..2f)
        Slider(slider, { slider.value = it; portion((it * 10).roundToInt() / 10.0) })
    }
    Field("Meal", name, { name = it }, numeric = false)
    Field("Calories (kcal)", calories.text, { calories.type(it, factor) })
    Field("Carbs (g)", carbs.text, { carbs.type(it, factor) })
    Field("Protein (g)", protein.text, { protein.type(it, factor) })
    Field("Fat (g)", fat.text, { fat.type(it, factor) })
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Save as favourite", Modifier.weight(1f))
        Switch(star, { star = it })
    }
    val kcal = calories.text.number()?.takeIf { it <= 20_000 }
    val amount = grams.number()?.takeIf { it in 1.0..5000.0 }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            {
                onSave(
                    MealEntity(
                        0, name.trim(), kcal!!.roundToInt(), carbs.text.number() ?: 0.0, protein.text.number() ?: 0.0,
                        fat.text.number() ?: 0.0, 0, if (weighed) amount else null,
                    ),
                    star.takeIf { it != favorite },
                )
            },
            enabled = name.isNotBlank() && kcal != null && (!weighed || amount != null),
        ) { Text("Save meal") }
        OutlinedButton(onCancel) { Text(if (onDelete == null) "Discard" else "Cancel") }
        if (onDelete != null) TextButton(onDelete) { Text("Delete") }
    }
}

/** A number field whose value follows the portion. */
private class Scaled(private val base: MutableState<Double?>, private val shown: MutableState<String>, private val whole: Boolean) {
    val text get() = shown.value

    fun type(value: String, factor: Double) {
        shown.value = value
        base.value = value.number()?.div(factor)
    }

    fun rescale(factor: Double) {
        base.value?.let { shown.value = format(it * factor, whole) }
    }
}

private fun format(value: Double, whole: Boolean) = if (whole) value.roundToInt().toString() else value.one()

@Composable
private fun scaledField(key: Any?, initial: Double?, factor: Double, whole: Boolean = false): Scaled {
    val base = rememberSaveable(key) { mutableStateOf(initial) }
    val shown = rememberSaveable(key) { mutableStateOf(initial?.let { format(it * factor, whole) }.orEmpty()) }
    return Scaled(base, shown, whole)
}
