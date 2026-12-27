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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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

@Composable
fun NutritionScreen(
    state: UiState,
    onDelete: (Long) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NutritionViewModel = viewModel(),
) {
    val scan by viewModel.scan.collectAsStateWithLifecycle()
    val context = LocalContext.current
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
            Text("Working on it")
            TextButton({ viewModel.show(Scan.Idle) }) { Text("Hide") }
        }
        is Scan.Review -> Page("Check meal", modifier) {
            Review(current.meal, viewModel::save) { viewModel.show(Scan.Idle) }
        }
        else -> Page("Food", modifier) {
            if (current is Scan.Failed) Bento { Text(current.message) }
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
            MealHistory(state.meals, onDelete)
        }
    }
}

@Composable
private fun MealHistory(meals: List<MealEntity>, onDelete: (Long) -> Unit) {
    if (meals.isEmpty()) Text("No meals logged yet.", color = Muted)
    val format = DateTimeFormatter.ofPattern("d MMM, HH:mm")
    meals.forEach { meal ->
        Bento {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(meal.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton({ onDelete(meal.id) }) { Text("Delete") }
            }
            Text("${meal.calories} kcal. C ${meal.carbsG.one()} g, P ${meal.proteinG.one()} g, F ${meal.fatG.one()} g")
            Text(format.format(Instant.ofEpochMilli(meal.atMillis).atZone(ZoneId.systemDefault())), color = Muted)
        }
    }
}

/** Every value is editable before saving. The slider rescales the original estimate. */
@Composable
internal fun Review(
    meal: MealEstimate?,
    onSave: (String, Int, Double, Double, Double) -> Unit,
    onCancel: () -> Unit,
) {
    var portion by remember(meal) { mutableFloatStateOf(1f) }
    var name by remember(meal) { mutableStateOf(meal?.name.orEmpty()) }
    val shown = meal?.scaled(portion.toDouble())
    var calories by remember(shown) { mutableStateOf(shown?.calories?.toString().orEmpty()) }
    var carbs by remember(shown) { mutableStateOf(shown?.carbsG?.one().orEmpty()) }
    var protein by remember(shown) { mutableStateOf(shown?.proteinG?.one().orEmpty()) }
    var fat by remember(shown) { mutableStateOf(shown?.fatG?.one().orEmpty()) }

    if (meal != null) {
        Text("Estimate, confidence ${(meal.confidence * 100).roundToInt()}%", color = Muted)
        Text("Portion ${portion.toDouble().one()}x")
        val slider = rememberSliderState(value = 1f, trackRange = 0.5f..2f)
        Slider(slider, { slider.value = it; portion = (it * 10).roundToInt() / 10f })
    }
    Field("Meal", name, { name = it }, numeric = false)
    Field("Calories (kcal)", calories, { calories = it })
    Field("Carbs (g)", carbs, { carbs = it })
    Field("Protein (g)", protein, { protein = it })
    Field("Fat (g)", fat, { fat = it })
    val kcal = calories.number()?.takeIf { it <= 20_000 }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
            { onSave(name.trim(), kcal!!.roundToInt(), carbs.number() ?: 0.0, protein.number() ?: 0.0, fat.number() ?: 0.0) },
            enabled = name.isNotBlank() && kcal != null,
        ) { Text("Save meal") }
        OutlinedButton(onCancel) { Text("Discard") }
    }
}
