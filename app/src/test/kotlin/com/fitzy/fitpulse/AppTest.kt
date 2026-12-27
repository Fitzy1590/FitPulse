package com.fitzy.fitpulse

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.fitzy.fitpulse.core.database.FitDatabase
import com.fitzy.fitpulse.core.database.seedEntities
import com.fitzy.fitpulse.feature.exercise.demos
import com.fitzy.fitpulse.feature.exercise.pose
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppTest {
    @Test fun seedingKeepsFlags() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Application>(), FitDatabase::class.java).build()
        val dao = db.dao()
        dao.seed(seedEntities())
        dao.favorite("Lunges", true)
        dao.ban("High Knees", true)
        dao.seed(seedEntities())
        val all = dao.exercises().first()
        assertEquals(seedEntities().size, all.size)
        assertTrue(all.single { it.name == "Lunges" }.isFavorite)
        assertTrue(all.single { it.name == "High Knees" }.isBanned)
        db.close()
    }

    @Test fun everyExerciseHasADemoWithElevenPoints() {
        seedEntities().forEach { exercise ->
            val demo = demos.getValue(exercise.name)
            listOf(demo.from, demo.to).forEach { assertEquals(exercise.name, 22, it.trim().split(Regex("\\s+")).size) }
        }
    }

    @Test fun everyDemoMoves() {
        demos.forEach { (name, demo) ->
            assertTrue(name, (0..3).map { demo.pose(it / 4f) }.distinct().size > 1)
        }
    }
}
