package com.fitzy.fitpulse.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Everything the user typed or logged. The API key is left out on purpose. */
@Serializable
data class Backup(
    val version: Int = 1,
    val profile: Profile = Profile(),
    val meals: List<Meal> = emptyList(),
    val weights: List<Weight> = emptyList(),
    val water: List<Water> = emptyList(),
    val exercises: List<Flag> = emptyList(),
    val workouts: List<Workout> = emptyList(),
    val foods: List<Food> = emptyList(),
    val habits: List<Habit> = emptyList(),
) {
    @Serializable data class Profile(
        val heightCm: Double? = null, val ageYears: Int? = null, val sex: Sex? = null, val targetKg: Double? = null,
        val pace: Pace = Pace.KEEP, val budgetKcal: Int? = null,
    )
    @Serializable data class Meal(
        val name: String, val calories: Int, val carbsG: Double, val proteinG: Double, val fatG: Double,
        val atMillis: Long, val grams: Double? = null,
    )
    @Serializable data class Weight(val epochDay: Long, val kg: Double)
    @Serializable data class Water(val ml: Int, val atMillis: Long)
    @Serializable data class Flag(val name: String, val favorite: Boolean, val banned: Boolean)
    @Serializable data class Workout(val name: String, val seconds: Int, val atMillis: Long)
    @Serializable data class Habit(val epochDay: Long, val habit: String, val amount: Int)
    @Serializable data class Food(
        val name: String, val calories: Int, val carbsG: Double, val proteinG: Double, val fatG: Double, val grams: Double? = null,
    )
}

private val format = Json { ignoreUnknownKeys = true }

fun Backup.encode(): String = format.encodeToString(this)

/** Null for anything that is not a FitPulse backup this version understands. */
fun decodeBackup(text: String): Backup? {
    if (!text.contains("\"meals\"") && !text.contains("\"profile\"")) return null
    return runCatching { format.decodeFromString<Backup>(text) }.getOrNull()?.takeIf { it.version == 1 }?.sanitized()
}

/** A file is untrusted input: values outside what the app accepts would crash the formulas later. */
private fun Backup.sanitized() = copy(
    profile = profile.copy(
        heightCm = profile.heightCm?.takeIf { it in 80.0..250.0 },
        ageYears = profile.ageYears?.takeIf { it in 13..120 },
        targetKg = profile.targetKg?.takeIf { it in 20.0..400.0 },
        budgetKcal = profile.budgetKcal?.takeIf { it in 1200..6000 },
    ),
    weights = weights.filter { it.kg in 20.0..400.0 },
    water = water.filter { it.ml in 1..5000 },
)
