package com.fitzy.fitpulse.domain

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.double
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

enum class Skin(val label: String) { LIGHTER("Fair to olive"), DARKER("Brown or dark"), HIGH_RISK("High skin cancer risk") }

data class SunTarget(val minutes: Int, val advice: String)

/**
 * Daily outdoor minutes from the 2024 Australian position statement "Balancing the risks and benefits of
 * sun exposure". [uvMax] is today's forecast maximum; [covered] means only face, hands and forearms show.
 */
fun sunTarget(skin: Skin, uvMax: Double, covered: Boolean): SunTarget {
    val strong = uvMax >= 3
    if (skin == Skin.HIGH_RISK) {
        return SunTarget(
            15,
            "Get daylight in shade or early in the day, not for vitamin D. Ask your doctor about a supplement." +
                if (strong) " UV is 3 or more: cover up and wear sunscreen outside." else "",
        )
    }
    val darker = skin == Skin.DARKER
    return if (strong) {
        SunTarget(
            if (darker) 20 else if (covered) 15 else 8,
            "Mid-morning or mid-afternoon is best. After your minutes, or if you stay out longer, " +
                "use sunscreen and cover up." + if (uvMax >= 8) " UV is very high: avoid the middle of the day." else "",
        )
    } else {
        SunTarget(
            if (darker) 60 else 30,
            "UV is low: go out around midday with some skin showing. In autumn and winter a " +
                "10 microgram vitamin D supplement is also worth considering.",
        )
    }
}

/** Fruit and vegetables: 400 g a day (WHO), counted as five 80 g portions. */
const val PRODUCE_PORTIONS = 5
/** Muscle strengthening days a week (WHO 2020 guidelines). */
const val STRENGTH_DAYS = 2
/** 150 moderate minutes a week (WHO), spread over seven days. */
const val ACTIVE_MINUTES = 22
/** Adults 18 to 60 need 7 or more hours (CDC). */
const val SLEEP_MINUTES = 7 * 60

data class Place(val name: String, val latitude: Double, val longitude: Double)

/** First match from the Open-Meteo geocoding reply. */
fun parsePlace(response: String): Place? = runCatching {
    val first = Json.parseToJsonElement(response).jsonObject.getValue("results").jsonArray.first().jsonObject
    Place(
        listOfNotNull(first["name"]?.jsonPrimitive?.content, first["country"]?.jsonPrimitive?.content).joinToString(", "),
        first.getValue("latitude").jsonPrimitive.double,
        first.getValue("longitude").jsonPrimitive.double,
    )
}.getOrNull()

/** Today's maximum UV index from the Open-Meteo forecast reply. */
fun parseUvMax(response: String): Double? = runCatching {
    Json.parseToJsonElement(response).jsonObject.getValue("daily").jsonObject.getValue("uv_index_max")
        .jsonArray.first().jsonPrimitive.doubleOrNull?.takeIf { it in 0.0..30.0 }
}.getOrNull()

/** Longest session one timer run can add, so a forgotten timer does not log a whole day. */
const val MAX_SUN_SESSION = 180

/** Whole minutes to log for a sun timer started at [startedAt]. */
fun sunSessionMinutes(startedAt: Long, now: Long): Int = ((now - startedAt + 30_000) / 60_000).coerceIn(0, MAX_SUN_SESSION.toLong()).toInt()

/** What the evening reminder lists. A null target or count means it is unknown, so it is left out. */
fun unfinishedGoals(
    waterMl: Int, waterGoalMl: Int?, sunMinutes: Int, sunTarget: Int?, portions: Int, activeMinutes: Int?,
): List<String> = buildList {
    if (waterGoalMl != null && waterMl < waterGoalMl) add("${waterGoalMl - waterMl} mL water")
    if (sunTarget != null && sunMinutes < sunTarget) add("${sunTarget - sunMinutes} min daylight")
    if (portions < PRODUCE_PORTIONS) add("${PRODUCE_PORTIONS - portions} fruit or veg")
    if (activeMinutes != null && activeMinutes < ACTIVE_MINUTES) add("${ACTIVE_MINUTES - activeMinutes} active min")
}
