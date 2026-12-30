package com.fitzy.fitpulse

import android.net.Uri
import android.os.Looper
import androidx.test.core.app.ApplicationProvider
import com.fitzy.fitpulse.core.database.FoodEntity
import com.fitzy.fitpulse.core.database.HabitEntity
import com.fitzy.fitpulse.core.database.MealEntity
import com.fitzy.fitpulse.core.database.WaterEntity
import com.fitzy.fitpulse.core.database.WeightEntity
import com.fitzy.fitpulse.core.database.WorkoutEntity
import com.fitzy.fitpulse.core.database.seedEntities
import com.fitzy.fitpulse.core.prefs.Settings
import com.fitzy.fitpulse.domain.Sex
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/** What moving to the release build relies on: save a file, lose everything, get it back. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = SmokeApp::class)
class BackupRoundTripTest {
    @Test fun everyLogAndTheProfileSurviveAWipe() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<SmokeApp>()
        val dao = app.dao
        dao.seed(seedEntities())
        dao.favorite("Lunges", true)
        dao.ban("High Knees", true)
        dao.addMeal(MealEntity(0, "Oats", 300, 50.0, 10.0, 6.0, 1_000, 80.0))
        dao.putWeight(WeightEntity(20_000, 84.5))
        dao.addWater(WaterEntity(ml = 250, atMillis = 2_000))
        dao.addWorkout(WorkoutEntity(name = "Lunges", seconds = 30, atMillis = 3_000))
        dao.putFood(FoodEntity("Oats", 300, 50.0, 10.0, 6.0, 80.0))
        dao.putHabit(HabitEntity(20_000, "sun", 15))
        app.prefs.save(Settings(heightCm = 178.0, ageYears = 34, sex = Sex.MALE, targetKg = 80.0, budgetKcal = 2200))

        suspend fun everything() = listOf(
            dao.meals().first().map { it.copy(id = 0) }, dao.weights().first(), dao.water().first().map { it.copy(id = 0) },
            dao.workouts().first().map { it.copy(id = 0) }, dao.foods().first(), dao.habits().first(), dao.exercises().first(),
        )
        val before = everything()
        val viewModel = AppViewModel(app)
        fun await(notice: String) {
            val end = System.currentTimeMillis() + 10_000
            while (viewModel.notice.value != notice) {
                check(System.currentTimeMillis() < end) { "Stuck at ${viewModel.notice.value}" }
                shadowOf(Looper.getMainLooper()).idle()
                Thread.sleep(10)
            }
        }
        val file = Uri.fromFile(File(app.cacheDir, "backup.json"))
        viewModel.export(file)
        await("Backup saved.")

        withContext(Dispatchers.IO) { app.db.clearAllTables() }
        dao.seed(seedEntities())
        app.prefs.save(Settings())
        viewModel.restore(file)
        await("Backup restored.")

        assertEquals(before, everything())
        val profile = app.prefs.settings.first()
        assertEquals(178.0, profile.heightCm!!, 0.0)
        assertEquals(Sex.MALE, profile.sex)
        assertEquals(2200, profile.budgetKcal)
        assertEquals(true, profile.onboarded)
        // The settings store is one per JVM, so leave it as a new install for the next test.
        app.prefs.save(Settings())
    }
}
