package com.fitzy.fitpulse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fitzy.fitpulse.core.database.ExerciseEntity
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.core.database.WaterEntity
import com.fitzy.fitpulse.core.database.WeightEntity
import com.fitzy.fitpulse.core.healthconnect.HealthSnapshot
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.domain.bmr
import com.fitzy.fitpulse.domain.netCalories
import com.fitzy.fitpulse.domain.waterGoalMl
import com.fitzy.fitpulse.widget.refreshWidget
import java.time.LocalDate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class UiState(
    val settings: Settings = Settings(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val meals: List<MealEntity> = emptyList(),
    val weights: List<WeightEntity> = emptyList(),
    val waterMl: Int = 0,
    val health: HealthSnapshot = HealthSnapshot(),
    val dayStartMillis: Long = 0,
) {
    val weightKg get() = weights.lastOrNull()?.kg
    val eatenKcal get() = meals.filter { it.atMillis >= dayStartMillis }.sumOf { it.calories }
    val bmrKcal: Double?
        get() {
            val kg = weightKg ?: return null
            val cm = settings.heightCm ?: return null
            val age = settings.ageYears ?: return null
            return bmr(kg, cm, age, settings.sex)
        }
    val netKcal get() = bmrKcal?.let { netCalories(eatenKcal.toDouble(), health.activeKcal, it) }
    val waterGoal get() = weightKg?.let { waterGoalMl(it, health.exerciseMinutes) }
}

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FitPulseApp
    private val day = MutableStateFlow(app.startOfToday())
    private val health = MutableStateFlow(HealthSnapshot())

    private val stored = combine(app.prefs.settings, app.dao.exercises(), app.dao.meals(), app.dao.weights()) { s, e, m, w ->
        UiState(settings = s, exercises = e, meals = m, weights = w)
    }

    val state = combine(stored, day.flatMapLatest { app.dao.waterSince(it) }, health, day) { base, water, snapshot, start ->
        base.copy(waterMl = water, health = snapshot, dayStartMillis = start)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    val healthPermissions get() = app.health.permissions()

    fun refresh() = launch {
        day.value = app.startOfToday()
        health.value = app.health.snapshot()
        refreshWidget(app)
    }

    fun addWater(ml: Int) = launch {
        if (ml in 1..5000) app.dao.addWater(WaterEntity(ml = ml, atMillis = System.currentTimeMillis()))
        refreshWidget(app)
    }

    fun undoWater() = launch { app.dao.undoWater(day.value); refreshWidget(app) }
    fun favorite(name: String, on: Boolean) = launch { app.dao.favorite(name, on) }
    fun ban(name: String, on: Boolean) = launch { app.dao.ban(name, on) }
    fun logWeight(kg: Double) = launch {
        if (kg in 20.0..400.0) app.dao.putWeight(WeightEntity(LocalDate.now().toEpochDay(), kg))
    }
    fun deleteMeal(id: Long) = launch { app.dao.deleteMeal(id); refreshWidget(app) }
    fun save(settings: Settings) = launch { app.prefs.save(settings) }
    fun saveKey(key: String) = launch { app.prefs.saveKey(key) }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch { block() }
    }
}
