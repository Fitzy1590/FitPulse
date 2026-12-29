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

    /** A 0.1.x database keeps its logs through the upgrade, and Room accepts the result. */
    @Test fun upgradeFromVersionOneKeepsData() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val schema = java.io.File("schemas/com.fitzy.fitpulse.core.database.FitDatabase/1.json").readText()
        val v1 = context.openOrCreateDatabase("old.db", 0, null)
        val database = org.json.JSONObject(schema).getJSONObject("database")
        val entities = database.getJSONArray("entities")
        repeat(entities.length()) {
            val entity = entities.getJSONObject(it)
            v1.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", entity.getString("tableName")))
        }
        val setup = database.getJSONArray("setupQueries")
        repeat(setup.length()) { v1.execSQL(setup.getString(it)) }
        v1.execSQL("INSERT INTO meals (name, calories, carbsG, proteinG, fatG, atMillis) VALUES ('Oats', 300, 50, 10, 6, 1)")
        v1.version = 1
        v1.close()
        val db = FitDatabase.open(context, "old.db")
        assertEquals("Oats", db.dao().meals().first().single().name)
        assertTrue(db.dao().foods().first().isEmpty())
        db.dao().newHabit(com.fitzy.fitpulse.core.database.HabitEntity(1, "sun", 0))
        db.dao().bumpHabit(1, "sun", 10)
        db.dao().bumpHabit(1, "sun", -15)
        assertEquals(0, db.dao().habits().first().single().amount)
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
