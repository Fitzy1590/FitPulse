package com.fitzy.fitpulse.feature.nutrition

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitzy.fitpulse.FitPulseApp
import com.fitzy.fitpulse.core.database.FoodEntity
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.core.diag.Diag
import kotlinx.coroutines.CancellationException
import com.fitzy.fitpulse.domain.MealEstimate
import com.fitzy.fitpulse.widget.refreshWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface Scan {
    data object Idle : Scan
    data object Camera : Scan
    data object Busy : Scan
    /** [editing] is set when changing a saved meal. */
    data class Review(val meal: MealEstimate?, val editing: MealEntity? = null) : Scan
    data class Failed(val message: String) : Scan
}

class NutritionViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FitPulseApp
    private val recognizer: FoodRecognizer = FallbackRecognizer(app.prefs, app.scope)
    private val mutable = MutableStateFlow<Scan>(Scan.Idle)
    val scan = mutable.asStateFlow()
    private var job: Job? = null

    /** Moving anywhere else cancels a scan in flight, so it cannot reopen the screen later. */
    fun show(next: Scan) {
        job?.cancel()
        mutable.value = next
    }

    fun analyse(photo: Bitmap) = run { recognizer.analyse(photo) }
    fun barcode(code: String) = run { lookUpBarcode(code) }

    private fun run(block: suspend () -> MealEstimate) {
        show(Scan.Busy)
        job = viewModelScope.launch {
            mutable.value = try {
                Scan.Review(block())
            } catch (e: ScanException) {
                Scan.Failed(e.message.orEmpty())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Diag.error("food scan", e)
                Scan.Failed("Something went wrong. Try again or enter it by hand.")
            }
        }
    }

    /** Adds the meal, or replaces the one with the same id. */
    fun save(meal: MealEntity, favorite: Boolean? = null) {
        viewModelScope.launch {
            app.dao.addMeal(meal)
            if (favorite == true) app.dao.putFood(meal.asFood())
            if (favorite == false) app.dao.deleteFood(meal.name)
            refreshWidget(app)
            show(Scan.Idle)
        }
    }

    fun delete(id: Long) {
        viewModelScope.launch {
            app.dao.deleteMeal(id)
            refreshWidget(app)
            show(Scan.Idle)
        }
    }
}

fun MealEntity.asFood() = FoodEntity(name, calories, carbsG, proteinG, fatG, grams)
