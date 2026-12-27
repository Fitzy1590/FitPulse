package com.fitzy.fitpulse.domain

import kotlin.random.Random

data class Exercise(val name: String, val isFavorite: Boolean = false, val isBanned: Boolean = false)

val seedExercises: List<Exercise> = listOf(
    "Wall Sits", "Jumping Jacks", "Desk Stretches", "Bodyweight Squats", "High Knees",
    "Chair Dips", "Plank Holds", "Glute Bridges", "Mountain Climbers", "Arm Circles",
    "Standing Calf Raises", "Lunges", "Side Planks", "Bicycle Crunches", "Doorway Chest Stretch",
).map { Exercise(it) }

/** Random pick that never returns a banned exercise; null when the deck is empty. */
fun roll(exercises: List<Exercise>, random: Random, favoritesOnly: Boolean = false): Exercise? =
    exercises.filter { !it.isBanned && (!favoritesOnly || it.isFavorite) }.randomOrNull(random)

enum class Effort { LIGHT, MODERATE, HARD }

data class Category(val effort: Effort, val area: String)

val exerciseCategories: Map<String, Category> = buildMap {
    fun add(effort: Effort, area: String, vararg names: String) = names.forEach { put(it, Category(effort, area)) }
    add(Effort.LIGHT, "Back and neck", "Desk Stretches")
    add(Effort.LIGHT, "Calves", "Standing Calf Raises")
    add(Effort.LIGHT, "Chest", "Doorway Chest Stretch")
    add(Effort.LIGHT, "Glutes", "Glute Bridges")
    add(Effort.LIGHT, "Shoulders", "Arm Circles")
    add(Effort.MODERATE, "Arms", "Chair Dips")
    add(Effort.MODERATE, "Core", "Plank Holds", "Side Planks")
    add(Effort.MODERATE, "Legs", "Wall Sits", "Bodyweight Squats", "Lunges")
    add(Effort.HARD, "Core", "Bicycle Crunches")
    add(Effort.HARD, "Full body", "Jumping Jacks", "High Knees", "Mountain Climbers")
}

/** Spoken cue with [left] seconds to go in a [total] second set; null for silence. */
fun timerCue(left: Int, total: Int): String? = when {
    left >= total || left <= 0 -> null
    left == 20 || left == 10 || left == 5 -> "$left seconds left"
    left <= 3 -> "$left"
    else -> null
}
