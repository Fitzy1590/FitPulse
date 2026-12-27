package com.fitzy.fitpulse.feature.nutrition

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitzy.fitpulse.FitPulseApp
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.domain.MealEstimate
import com.fitzy.fitpulse.widget.refreshWidget
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Scan {
    data object Idle : Scan
    data object Camera : Scan
    data object Busy : Scan
    data class Review(val meal: MealEstimate?) : Scan
    data class Failed(val message: String) : Scan
}

class NutritionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FitPulseApp
    private val recognizer: FoodRecognizer = FallbackRecognizer(app.prefs, app.scope)
    private val mutable = MutableStateFlow<Scan>(Scan.Idle)
    val scan = mutable.asStateFlow()

    fun show(next: Scan) {
        mutable.value = next
    }

    fun analyse(photo: Bitmap) = run { recognizer.analyse(photo) }
    fun barcode(code: String) = run { lookUpBarcode(code) }

    private fun run(block: suspend () -> MealEstimate) {
        mutable.value = Scan.Busy
        viewModelScope.launch {
            mutable.value = try {
                Scan.Review(block())
            } catch (e: ScanException) {
                Scan.Failed(e.message.orEmpty())
            }
        }
    }

    fun save(name: String, calories: Int, carbs: Double, protein: Double, fat: Double) {
        viewModelScope.launch {
            app.dao.addMeal(
                MealEntity(name = name, calories = calories, carbsG = carbs, proteinG = protein, fatG = fat, atMillis = System.currentTimeMillis()),
            )
            refreshWidget(app)
            mutable.value = Scan.Idle
        }
    }
}
