package com.fitzy.fitpulse

import android.app.Application
import android.net.Uri
import com.fitzy.fitpulse.core.diag.Diag
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.fitzy.fitpulse.core.database.ExerciseEntity
import com.fitzy.fitpulse.core.database.FoodEntity
import com.fitzy.fitpulse.core.database.HabitEntity
import com.fitzy.fitpulse.feature.today.OpenMeteo
import com.fitzy.fitpulse.feature.today.STRENGTH
import kotlin.math.roundToInt
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.core.database.WaterEntity
import com.fitzy.fitpulse.core.database.WeightEntity
import com.fitzy.fitpulse.core.database.WorkoutEntity
import com.fitzy.fitpulse.core.healthconnect.HealthSnapshot
import com.fitzy.fitpulse.core.notifications.scheduleEveningReminder
import com.fitzy.fitpulse.core.notifications.scheduleMoveReminder
import com.fitzy.fitpulse.core.notifications.scheduleSunAlert
import com.fitzy.fitpulse.domain.sunSessionMinutes
import com.fitzy.fitpulse.domain.sunTarget
import com.fitzy.fitpulse.feature.today.SUN
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.domain.Backup
import com.fitzy.fitpulse.domain.Targets
import com.fitzy.fitpulse.domain.bmr
import com.fitzy.fitpulse.domain.decodeBackup
import com.fitzy.fitpulse.domain.encode
import com.fitzy.fitpulse.domain.targets
import com.fitzy.fitpulse.domain.waterGoalMl
import com.fitzy.fitpulse.widget.refreshWidget
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun epochDayOf(millis: Long): Long = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()

data class UiState(
    val loaded: Boolean = false,
    val settings: Settings = Settings(),
    val exercises: List<ExerciseEntity> = emptyList(),
    val meals: List<MealEntity> = emptyList(),
    val weights: List<WeightEntity> = emptyList(),
    val water: List<WaterEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val foods: List<FoodEntity> = emptyList(),
    val health: HealthSnapshot = HealthSnapshot(),
    val steps: Map<Long, Long> = emptyMap(),
    val today: Long = LocalDate.now().toEpochDay(),
    val habits: List<HabitEntity> = emptyList(),
) {
    fun habit(key: String) = habits.firstOrNull { it.epochDay == today && it.habit == key }?.amount ?: 0
    /** Today's UV only; yesterday's forecast is never reused. */
    val uvToday get() = settings.uvMax.takeIf { settings.uvDay == today }
    val uvLabel: String
        get() = uvToday?.let {
            if (settings.city != null) "UV up to ${it.roundToInt()} today in ${settings.city}"
            else if (it >= 3) "UV 3 or more today" else "UV below 3 today"
        }.orEmpty()
    val activeMinutes: Int
        get() = maxOf(
            health.exerciseMinutes ?: 0,
            workouts.filter { epochDayOf(it.atMillis) == today }.sumOf { it.seconds } / 60,
        )
    /** Days since Monday with a strength session ticked. */
    val strengthDays: Int
        get() {
            val monday = today - (LocalDate.ofEpochDay(today).dayOfWeek.value - 1)
            return habits.count { it.habit == STRENGTH && it.amount > 0 && it.epochDay in monday..today }
        }
    val weightKg get() = weights.lastOrNull()?.kg
    val eatenToday get() = meals.filter { epochDayOf(it.atMillis) == today }
    val eatenKcal get() = eatenToday.sumOf { it.calories }
    val waterMl get() = water.filter { epochDayOf(it.atMillis) == today }.sumOf { it.ml }
    val bmrKcal: Double?
        get() {
            val kg = weightKg ?: return null
            val cm = settings.heightCm ?: return null
            val age = settings.ageYears ?: return null
            val sex = settings.sex ?: return null
            return bmr(kg, cm, age, sex)
        }
    val targets: Targets?
        get() {
            val bmr = bmrKcal ?: return null
            return targets(bmr, weightKg ?: return null, health.activeKcal, settings.pace, settings.budgetKcal)
        }
    val waterGoal get() = weightKg?.let { waterGoalMl(it, health.exerciseMinutes ?: 0) }
}

private data class Logs(
    val meals: List<MealEntity>, val water: List<WaterEntity>, val workouts: List<WorkoutEntity>, val foods: List<FoodEntity>, val habits: List<HabitEntity>,
)

private data class Live(val health: HealthSnapshot = HealthSnapshot(), val steps: Map<Long, Long> = emptyMap(), val today: Long = LocalDate.now().toEpochDay())

class AppViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as FitPulseApp
    private val live = MutableStateFlow(Live())
    private val message = MutableStateFlow<String?>(null)
    /** Result of the last backup or restore. */
    val notice get() = message

    private val logs = combine(app.dao.meals(), app.dao.water(), app.dao.workouts(), app.dao.foods(), app.dao.habits(), ::Logs)

    val state = combine(app.prefs.settings, app.dao.exercises(), app.dao.weights(), logs, live) { s, e, w, l, now ->
        UiState(true, s, e, l.meals, w, l.water, l.workouts, l.foods, now.health, now.steps, now.today, l.habits)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    /** Two quick taps must not both read the same running timer and save it twice. */
    private val sun = Mutex()

    val healthPermissions get() = app.health.permissions()

    fun refresh() = launch {
        live.value = live.value.copy(today = LocalDate.now().toEpochDay())
        live.value = Live(app.health.snapshot(), app.health.dailySteps(30))
        refreshWidget(app)
        updateUv()
    }

    /** Once a day, and only after the user has entered a city. */
    private suspend fun updateUv() {
        val s = app.prefs.settings.first()
        val today = LocalDate.now().toEpochDay()
        if (s.latitude == null || s.longitude == null || s.uvDay == today) return
        val uv = OpenMeteo.maxToday(s.latitude, s.longitude) ?: return
        app.prefs.save(app.prefs.settings.first().copy(uvMax = uv, uvDay = today))
    }

    fun setCity(city: String) = launch {
        message.value = "Looking up the UV forecast…"
        val place = OpenMeteo.place(city.trim())
        val uv = place?.let { OpenMeteo.maxToday(it.latitude, it.longitude) }
        if (place == null || uv == null) {
            message.value = "Could not get the UV forecast. Check the city name and your connection."
            return@launch
        }
        app.prefs.save(
            app.prefs.settings.first().copy(
                city = place.name, latitude = place.latitude, longitude = place.longitude,
                uvMax = uv, uvDay = LocalDate.now().toEpochDay(),
            ),
        )
        message.value = "UV forecast set for ${place.name}."
    }

    fun addHabit(habit: String, by: Int) = launch {
        val day = LocalDate.now().toEpochDay()
        app.dao.newHabit(HabitEntity(day, habit, 0))
        app.dao.bumpHabit(day, habit, by)
    }

    fun startSun() = launch {
        sun.withLock {
        val s = app.prefs.settings.first()
        if (s.sunStartedAt != null) return@withLock
        val day = LocalDate.now().toEpochDay()
        val done = app.dao.habits().first().firstOrNull { it.epochDay == day && it.habit == SUN }?.amount ?: 0
        val target = s.uvMax?.takeIf { s.uvDay == day }?.let { sunTarget(s.skin, it, s.covered).minutes }
        app.prefs.save(s.copy(sunStartedAt = System.currentTimeMillis()))
        scheduleSunAlert(app, target?.minus(done)?.takeIf { it > 0 })
        }
    }

    fun stopSun() = launch {
        sun.withLock {
        val s = app.prefs.settings.first()
        val started = s.sunStartedAt ?: return@withLock
        scheduleSunAlert(app, null)
        app.prefs.save(s.copy(sunStartedAt = null))
        val minutes = sunSessionMinutes(started, System.currentTimeMillis())
        if (minutes > 0) addHabit(SUN, minutes)
        }
    }

    fun addWater(ml: Int) = launch {
        if (ml in 1..5000) app.dao.addWater(WaterEntity(ml = ml, atMillis = System.currentTimeMillis()))
        refreshWidget(app)
    }

    fun undoWater() = launch { app.dao.undoWater(app.startOfToday()); refreshWidget(app) }
    fun favorite(name: String, on: Boolean) = launch { app.dao.favorite(name, on) }
    fun ban(name: String, on: Boolean) = launch { app.dao.ban(name, on) }
    fun logWorkout(name: String, seconds: Int) = launch {
        app.dao.addWorkout(WorkoutEntity(name = name, seconds = seconds, atMillis = System.currentTimeMillis()))
    }
    fun logWeight(kg: Double) = launch {
        if (kg in 20.0..400.0) app.dao.putWeight(WeightEntity(LocalDate.now().toEpochDay(), kg))
    }

    fun save(settings: Settings) = launch {
        val before = app.prefs.settings.first()
        app.prefs.save(settings)
        if (before.eveningReminder != settings.eveningReminder || before.eveningHour != settings.eveningHour) {
            scheduleEveningReminder(app, settings.eveningReminder, settings.eveningHour, replace = true)
        }
        if (before.sedentaryAlerts != settings.sedentaryAlerts || before.moveMinutes != settings.moveMinutes) {
            scheduleMoveReminder(app, settings.sedentaryAlerts, settings.moveMinutes, replace = true)
        }
    }
    fun saveKey(key: String) = launch { app.prefs.saveKey(key) }

    fun diagnostics(on: Boolean) = Diag.enable(app, on)

    /** Counts and switches only: no logged values, city or key. */
    fun exportDiagnostics(uri: Uri) = launch {
        val s = state.value
        val report = Diag.report(
            app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty(),
            listOf(
                "Rows: meals ${s.meals.size}, weights ${s.weights.size}, water ${s.water.size}, workouts ${s.workouts.size}, habits ${s.habits.size}",
                "Health Connect: available ${s.health.available}, granted ${s.health.granted}, has steps ${s.health.steps != null}",
                "Reminders: move ${s.settings.sedentaryAlerts} (${s.settings.moveMinutes} min), water ${s.settings.waterReminders}, evening ${s.settings.eveningReminder}",
                "Cloud scan: consent ${s.settings.cloudConsent}, key saved ${s.settings.hasKey}, model ${s.settings.model}",
                "Theme: ${s.settings.theme}",
            ),
        )
        withContext(Dispatchers.IO) { app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(report.toByteArray()) } }
        message.value = "Diagnostic package saved."
    }

    fun export(uri: Uri) = launch {
        val s = app.prefs.settings.first()
        val backup = Backup(
            profile = Backup.Profile(s.heightCm, s.ageYears, s.sex, s.targetKg, s.pace, s.budgetKcal),
            meals = app.dao.meals().first().map { Backup.Meal(it.name, it.calories, it.carbsG, it.proteinG, it.fatG, it.atMillis, it.grams) },
            weights = app.dao.weights().first().map { Backup.Weight(it.epochDay, it.kg) },
            water = app.dao.water().first().map { Backup.Water(it.ml, it.atMillis) },
            exercises = app.dao.exercises().first().map { Backup.Flag(it.name, it.isFavorite, it.isBanned) },
            workouts = app.dao.workouts().first().map { Backup.Workout(it.name, it.seconds, it.atMillis) },
            foods = app.dao.foods().first().map { Backup.Food(it.name, it.calories, it.carbsG, it.proteinG, it.fatG, it.grams) },
            habits = app.dao.habits().first().map { Backup.Habit(it.epochDay, it.habit, it.amount) },
        )
        val saved = runCatching {
            withContext(Dispatchers.IO) {
                app.contentResolver.openOutputStream(uri, "wt")!!.use { it.write(backup.encode().toByteArray()) }
            }
        }.isSuccess
        message.value = if (saved) "Backup saved." else "Could not write that file."
    }

    /** Replaces all logs with the file's contents, or changes nothing. */
    fun restore(uri: Uri) = launch {
        val backup = runCatching {
            withContext(Dispatchers.IO) { app.contentResolver.openInputStream(uri)!!.use { it.readBytes().decodeToString() } }
        }.getOrNull()?.let(::decodeBackup)
        if (backup == null) {
            message.value = "That file is not a FitPulse backup. Nothing changed."
            return@launch
        }
        app.db.withTransaction {
            val dao = app.dao
            dao.clearMeals(); dao.clearWater(); dao.clearWeights(); dao.clearWorkouts(); dao.clearFoods(); dao.clearHabits()
            backup.meals.forEach { dao.addMeal(MealEntity(0, it.name, it.calories, it.carbsG, it.proteinG, it.fatG, it.atMillis, it.grams)) }
            backup.weights.forEach { dao.putWeight(WeightEntity(it.epochDay, it.kg)) }
            backup.water.forEach { dao.addWater(WaterEntity(ml = it.ml, atMillis = it.atMillis)) }
            backup.exercises.forEach { dao.setFlags(it.name, it.favorite, it.banned) }
            backup.workouts.forEach { dao.addWorkout(WorkoutEntity(name = it.name, seconds = it.seconds, atMillis = it.atMillis)) }
            backup.habits.forEach { dao.putHabit(HabitEntity(it.epochDay, it.habit, it.amount)) }
            backup.foods.forEach { dao.putFood(FoodEntity(it.name, it.calories, it.carbsG, it.proteinG, it.fatG, it.grams)) }
        }
        val p = backup.profile
        app.prefs.save(
            app.prefs.settings.first().copy(
                heightCm = p.heightCm, ageYears = p.ageYears, sex = p.sex, targetKg = p.targetKg,
                pace = p.pace, budgetKcal = p.budgetKcal, onboarded = true,
            ),
        )
        refreshWidget(app)
        message.value = "Backup restored."
    }

    private fun launch(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // A failed read or write must not close the app.
                Diag.error("action", e)
                message.value = "Something went wrong. Nothing was lost; try again."
            }
        }
    }
}
