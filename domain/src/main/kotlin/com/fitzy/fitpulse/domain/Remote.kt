package com.fitzy.fitpulse.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.putJsonObject
import kotlin.math.roundToInt

const val MEAL_PROMPT =
    "Estimate the food on this plate. If there are several items, sum them. Reply with only one JSON object " +
        "with keys meal_name (string), estimated_calories (integer), carbs_g, protein_g, fat_g, volume_cm3, " +
        "confidence_score (0 to 1). If there is no food, set meal_name to an empty string."

fun geminiRequestBody(jpegBase64: String): String = buildJsonObject {
    putJsonArray("contents") {
        addJsonObject {
            putJsonArray("parts") {
                addJsonObject { put("text", MEAL_PROMPT) }
                addJsonObject {
                    putJsonObject("inline_data") {
                        put("mime_type", "image/jpeg")
                        put("data", jpegBase64)
                    }
                }
            }
        }
    }
    putJsonObject("generationConfig") { put("responseMimeType", "application/json") }
}.toString()

/** Text of the first candidate, or null when the response has another shape. */
fun geminiText(response: String): String? = runCatching {
    Json.parseToJsonElement(response).jsonObject.getValue("candidates").jsonArray.first()
        .jsonObject.getValue("content").jsonObject.getValue("parts").jsonArray
        .mapNotNull { it.jsonObject["text"]?.jsonPrimitive?.contentOrNull }
        .joinToString("").ifBlank { null }
}.getOrNull()

private fun JsonObject.number(key: String): Double? =
    (get(key) as? JsonPrimitive)?.doubleOrNull?.takeIf { it >= 0 && it.isFinite() }

private fun JsonElement?.obj(): JsonObject? = this as? JsonObject

/** Open Food Facts product per 100 g; null when the product or its calories are missing. */
fun parseProduct(response: String): MealEstimate? = runCatching {
    val product = Json.parseToJsonElement(response).jsonObject["product"].obj() ?: return null
    val nutrients = product["nutriments"].obj() ?: return null
    val kcal = nutrients.number("energy-kcal_100g") ?: return null
    val name = (product["product_name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return null
    MealEstimate(
        name = "$name (100 g)",
        calories = kcal.roundToInt(),
        carbsG = nutrients.number("carbohydrates_100g") ?: 0.0,
        proteinG = nutrients.number("proteins_100g") ?: 0.0,
        fatG = nutrients.number("fat_100g") ?: 0.0,
        volumeCm3 = 0.0,
        confidence = 1.0,
    )
}.getOrNull()

/** Share of the way from the first logged weight to the target, 0..1. */
fun weightProgress(startKg: Double, currentKg: Double, targetKg: Double): Double =
    if (startKg == targetKg) { if (currentKg == targetKg) 1.0 else 0.0 }
    else ((startKg - currentKg) / (startKg - targetKg)).coerceIn(0.0, 1.0)
