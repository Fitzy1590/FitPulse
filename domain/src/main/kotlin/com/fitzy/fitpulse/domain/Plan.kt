package com.fitzy.fitpulse.domain

import kotlin.math.roundToInt

enum class Pace(val label: String, val deltaKcal: Int) { LOSE("Lose", -500), KEEP("Maintain", 0), GAIN("Gain", 300) }

data class Targets(val kcal: Int, val proteinG: Int, val carbsG: Int, val fatG: Int)

const val MIN_BUDGET = 1200

/** An estimate: BMR at a sedentary factor, plus measured active burn, plus the chosen pace. */
fun targets(bmrKcal: Double, weightKg: Double, activeKcal: Double?, pace: Pace, overrideKcal: Int? = null): Targets {
    val kcal = overrideKcal ?: (bmrKcal * 1.2 + (activeKcal ?: 0.0) + pace.deltaKcal).roundToInt().coerceAtLeast(MIN_BUDGET)
    val protein = (weightKg * 1.6).coerceAtMost(kcal * 0.35 / 4)
    val fat = kcal * 0.3 / 9
    val carbs = ((kcal - protein * 4 - fat * 9) / 4).coerceAtLeast(0.0)
    return Targets(kcal, protein.roundToInt(), carbs.roundToInt(), fat.roundToInt())
}

/** Minutes between movement reminders. 15 is the shortest period Android's WorkManager allows. */
val MOVE_MINUTES = 15..480

/** Nudge unless it is quiet time or the step data shows movement since the last interval. */
fun shouldNudgeToMove(stepsInInterval: Long?, quiet: Boolean): Boolean =
    !quiet && (stepsInInterval == null || stepsInInterval < 50)

/** Water expected by [hour] (decimal), spread evenly from 07:00 to 22:00. */
fun expectedWaterMl(goalMl: Int, hour: Double): Int = (goalMl * ((hour - 7) / 15).coerceIn(0.0, 1.0)).roundToInt()

/** Remind only when more than a glass behind pace. */
fun shouldRemindWater(drunkMl: Int, goalMl: Int, quiet: Boolean, hour: Double): Boolean =
    !quiet && drunkMl < expectedWaterMl(goalMl, hour) - 200

const val WORK_SECONDS = 30
const val REST_SECONDS = 15

/** Moves for a routine of [minutes]: favorites first, never banned, repeating only if the deck is small. */
fun routine(deck: List<Exercise>, minutes: Int, random: kotlin.random.Random): List<String> {
    val allowed = deck.filter { !it.isBanned }
    if (allowed.isEmpty()) return emptyList()
    val count = minutes * 60 / (WORK_SECONDS + REST_SECONDS)
    val (favorites, rest) = allowed.shuffled(random).partition { it.isFavorite }
    val ordered = (favorites + rest).map { it.name }
    return List(count) { ordered[it % ordered.size] }
}
