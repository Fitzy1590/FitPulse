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
)

@Entity(tableName = "weights")
data class WeightEntity(@PrimaryKey val epochDay: Long, val kg: Double)

@Entity(tableName = "water")
data class WaterEntity(@PrimaryKey(autoGenerate = true) val id: Long = 0, val ml: Int, val atMillis: Long)

@Dao
interface FitDao {
    @Query("SELECT * FROM exercises ORDER BY name") fun exercises(): Flow<List<ExerciseEntity>>
    /** Idempotent: never overwrites favorite or banned flags. */
    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun seed(items: List<ExerciseEntity>)
    @Query("UPDATE exercises SET is_favorite = :on, is_banned = 0 WHERE name = :name") suspend fun favorite(name: String, on: Boolean)
    @Query("UPDATE exercises SET is_banned = :on, is_favorite = 0 WHERE name = :name") suspend fun ban(name: String, on: Boolean)

    @Query("SELECT * FROM meals ORDER BY atMillis DESC LIMIT 100") fun meals(): Flow<List<MealEntity>>
    @Insert suspend fun addMeal(meal: MealEntity)
    @Query("DELETE FROM meals WHERE id = :id") suspend fun deleteMeal(id: Long)

    @Query("SELECT * FROM weights ORDER BY epochDay") fun weights(): Flow<List<WeightEntity>>
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun putWeight(weight: WeightEntity)

    @Query("SELECT COALESCE(SUM(ml), 0) FROM water WHERE atMillis >= :since") fun waterSince(since: Long): Flow<Int>
    @Insert suspend fun addWater(water: WaterEntity)
    @Query("DELETE FROM water WHERE id = (SELECT MAX(id) FROM water WHERE atMillis >= :since)") suspend fun undoWater(since: Long)
}

@Database(entities = [ExerciseEntity::class, MealEntity::class, WeightEntity::class, WaterEntity::class], version = 1)
abstract class FitDatabase : RoomDatabase() {
    abstract fun dao(): FitDao

    companion object {
        fun open(context: Context) = Room.databaseBuilder(context, FitDatabase::class.java, "fitpulse.db").build()
    }
}

fun seedEntities() = seedExercises.map { ExerciseEntity(it.name) }
