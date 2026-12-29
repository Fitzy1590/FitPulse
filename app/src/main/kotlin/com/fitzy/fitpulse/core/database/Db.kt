package com.fitzy.fitpulse.core.database

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fitzy.fitpulse.domain.seedExercises
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "exercises")
data class ExerciseEntity(
    @PrimaryKey val name: String,
    @androidx.room.ColumnInfo(name = "is_favorite") val isFavorite: Boolean = false,
    @androidx.room.ColumnInfo(name = "is_banned") val isBanned: Boolean = false,
)

@Entity(tableName = "meals")
data class MealEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String, val calories: Int, val carbsG: Double, val proteinG: Double, val fatG: Double,
    val atMillis: Long,
    val grams: Double? = null,
)

@Entity(tableName = "weights")
data class WeightEntity(@PrimaryKey val epochDay: Long, val kg: Double)

@Entity(tableName = "water")
data class WaterEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ml: Int, val atMillis: Long)

@Entity(tableName = "workouts")
data class WorkoutEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val name: String, val seconds: Int, val atMillis: Long)

/** A food the user starred, to log again in one tap. */
@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey val name: String,
    val calories: Int, val carbsG: Double, val proteinG: Double, val fatG: Double, val grams: Double?,
)

/** One daily count per habit, such as sun minutes or fruit portions. */
@Entity(tableName = "habits", primaryKeys = ["epochDay", "habit"])
data class HabitEntity(val epochDay: Long, val habit: String, val amount: Int)

@Dao
interface FitDao {
    @Query("SELECT * FROM exercises ORDER BY name") fun exercises(): Flow<List<ExerciseEntity>>
    /** Idempotent: never overwrites favorite or banned flags. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun seed(items: List<ExerciseEntity>)
    @Query("UPDATE exercises SET is_favorite = :on, is_banned = 0 WHERE name = :name") suspend fun favorite(name: String, on: Boolean)
    @Query("UPDATE exercises SET is_banned = :on, is_favorite = 0 WHERE name = :name") suspend fun ban(name: String, on: Boolean)

    @Query("SELECT * FROM meals ORDER BY atMillis DESC") fun meals(): Flow<List<MealEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun addMeal(meal: MealEntity)

    @Query("SELECT * FROM water ORDER BY atMillis") fun water(): Flow<List<WaterEntity>>
    @Query("SELECT * FROM workouts ORDER BY atMillis DESC") fun workouts(): Flow<List<WorkoutEntity>>
    @Insert suspend fun addWorkout(workout: WorkoutEntity)
    @Query("SELECT * FROM foods ORDER BY name") fun foods(): Flow<List<FoodEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putFood(food: FoodEntity)
    @Query("DELETE FROM foods WHERE name = :name") suspend fun deleteFood(name: String)

    @Query("SELECT * FROM habits ORDER BY epochDay") fun habits(): Flow<List<HabitEntity>>
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun newHabit(habit: HabitEntity)
    @Query("UPDATE habits SET amount = MAX(0, amount + :by) WHERE epochDay = :day AND habit = :habit")
    suspend fun bumpHabit(day: Long, habit: String, by: Int)
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putHabit(habit: HabitEntity)
    @Query("DELETE FROM habits") suspend fun clearHabits()

    @Query("DELETE FROM meals") suspend fun clearMeals()
    @Query("DELETE FROM water") suspend fun clearWater()
    @Query("DELETE FROM weights") suspend fun clearWeights()
    @Query("DELETE FROM workouts") suspend fun clearWorkouts()
    @Query("DELETE FROM foods") suspend fun clearFoods()
    @Query("UPDATE exercises SET is_favorite = :favorite, is_banned = :banned WHERE name = :name")
    suspend fun setFlags(name: String, favorite: Boolean, banned: Boolean)
    @Query("DELETE FROM meals WHERE id = :id") suspend fun deleteMeal(id: Long)

    @Query("SELECT * FROM weights ORDER BY epochDay") fun weights(): Flow<List<WeightEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putWeight(weight: WeightEntity)

    @Query("SELECT COALESCE(SUM(ml), 0) FROM water WHERE atMillis >= :since") fun waterSince(since: Long): Flow<Int>
    @Insert suspend fun addWater(water: WaterEntity)
    @Query("DELETE FROM water WHERE id = (SELECT MAX(id) FROM water WHERE atMillis >= :since)") suspend fun undoWater(since: Long)
}

@Database(
    entities = [ExerciseEntity::class, MealEntity::class, WeightEntity::class, WaterEntity::class, WorkoutEntity::class, FoodEntity::class, HabitEntity::class],
    version = 3,
)
abstract class FitDatabase : RoomDatabase() {
    abstract fun dao(): FitDao

    companion object {
        fun open(context: Context, name: String = "fitpulse.db") =
            Room.databaseBuilder(context, FitDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build()
    }
}

/** 0.1.x to 0.2.0: adds only, so existing logs are untouched. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE meals ADD COLUMN grams REAL")
        db.execSQL("CREATE TABLE IF NOT EXISTS `workouts` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `seconds` INTEGER NOT NULL, `atMillis` INTEGER NOT NULL)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `foods` (`name` TEXT NOT NULL, `calories` INTEGER NOT NULL, `carbsG` REAL NOT NULL, `proteinG` REAL NOT NULL, `fatG` REAL NOT NULL, `grams` REAL, PRIMARY KEY(`name`))")
    }
}

/** 0.4.0: adds the habits table only. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `habits` (`epochDay` INTEGER NOT NULL, `habit` TEXT NOT NULL, `amount` INTEGER NOT NULL, PRIMARY KEY(`epochDay`, `habit`))")
    }
}

fun seedEntities() = seedExercises.map { ExerciseEntity(it.name) }
