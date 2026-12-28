package com.fitzy.fitpulse.domain

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.Transient
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Serializable
data class MealEstimate(
    @SerialName("meal_name") val name: String,
    @SerialName("estimated_calories") val calories: Int,
    @SerialName("carbs_g") val carbsG: Double,
    @SerialName("protein_g") val proteinG: Double,
    @SerialName("fat_g") val fatG: Double,
    @SerialName("volume_cm3") val volumeCm3: Double,
    @SerialName("confidence_score") val confidence: Double,
    /** Known only for weighed portions, such as a barcode product. Never read from a model. */
    @Transient val grams: Double? = null,
)

private val json = Json { ignoreUnknownKeys = true }

/** Model output is untrusted: returns null for anything that must not be saved. */
fun parseMeal(raw: String): MealEstimate? {
    val body = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```")
    val meal = runCatching { json.decodeFromString<MealEstimate>(body) }.getOrNull() ?: return null
    val amounts = listOf(meal.carbsG, meal.proteinG, meal.fatG, meal.volumeCm3)
    val valid = meal.name.isNotBlank() && meal.calories >= 0 &&
        amounts.all { it >= 0 && it.isFinite() } && meal.confidence in 0.0..1.0
    return meal.takeIf { valid }
}

/** Portion slider, 0.5x to 2.0x. */
fun MealEstimate.scaled(portion: Double): MealEstimate {
    val p = portion.coerceIn(0.5, 2.0)
    return copy(
        calories = (calories * p).roundToInt(),
        carbsG = carbsG * p,
        proteinG = proteinG * p,
        fatG = fatG * p,
        volumeCm3 = volumeCm3 * p,
    )
}
