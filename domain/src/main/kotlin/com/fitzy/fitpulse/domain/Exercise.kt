package com.fitzy.fitpulse.domain

import kotlin.random.Random

data class Exercise(val name: String, val isFavorite: Boolean = false, val isBanned: Boolean = false)

val seedExercises: List<Exercise> = listOf(
    "Wall Sits", "Jumping Jacks", "Desk Stretches", "Bodyweight Squats", "High Knees",
    "Chair Dips", "Plank Holds", "Glute Bridges", "Mountain Climbers", "Arm Circles",
    "Standing Calf Raises", "Lunges", "Side Planks", "Bicycle Crunches", "Doorway Chest Stretch",
    "Neck Side Tilts", "Neck Turns", "Shoulder Shrugs", "Seated Overhead Reach", "Seated Chest Opener",
    "Seated Spinal Twist", "Wrist Circles", "Seated Leg Extensions", "Seated Calf Raises", "Seated Knee Lifts",
    "Seated Cat Cow", "Seated Hamstring Stretch", "Desk Push-Ups", "Wall Push-Ups", "Sit to Stand",
    "Good Mornings", "Reverse Lunges", "Standing Marches", "Side Leg Raises", "Standing Side Bends",
    "Donkey Kicks", "Bird Dog", "Dead Bug", "Superman", "Push-Ups",
    "Squat Jumps", "Burpees", "Skaters", "Butt Kicks", "Jumping Lunges",
    "Pike Push-Ups", "Plank Shoulder Taps", "Diamond Push-Ups", "Floor Dips", "Leg Raises",
    "Russian Twists",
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
    add(Effort.LIGHT, "Back and neck", "Neck Side Tilts")
    add(Effort.LIGHT, "Back and neck", "Neck Turns")
    add(Effort.LIGHT, "Shoulders", "Shoulder Shrugs")
    add(Effort.LIGHT, "Shoulders", "Seated Overhead Reach")
    add(Effort.LIGHT, "Chest", "Seated Chest Opener")
    add(Effort.LIGHT, "Back and neck", "Seated Spinal Twist")
    add(Effort.LIGHT, "Arms", "Wrist Circles")
    add(Effort.LIGHT, "Legs", "Seated Leg Extensions")
    add(Effort.LIGHT, "Calves", "Seated Calf Raises")
    add(Effort.LIGHT, "Core", "Seated Knee Lifts")
    add(Effort.LIGHT, "Back and neck", "Seated Cat Cow")
    add(Effort.LIGHT, "Legs", "Seated Hamstring Stretch")
    add(Effort.MODERATE, "Chest", "Desk Push-Ups")
    add(Effort.MODERATE, "Chest", "Wall Push-Ups")
    add(Effort.MODERATE, "Legs", "Sit to Stand")
    add(Effort.MODERATE, "Back and neck", "Good Mornings")
    add(Effort.MODERATE, "Legs", "Reverse Lunges")
    add(Effort.MODERATE, "Full body", "Standing Marches")
    add(Effort.MODERATE, "Glutes", "Side Leg Raises")
    add(Effort.MODERATE, "Core", "Standing Side Bends")
    add(Effort.MODERATE, "Glutes", "Donkey Kicks")
    add(Effort.MODERATE, "Core", "Bird Dog")
    add(Effort.MODERATE, "Core", "Dead Bug")
    add(Effort.MODERATE, "Back and neck", "Superman")
    add(Effort.HARD, "Chest", "Push-Ups")
    add(Effort.HARD, "Legs", "Squat Jumps")
    add(Effort.HARD, "Full body", "Burpees")
    add(Effort.HARD, "Legs", "Skaters")
    add(Effort.HARD, "Legs", "Butt Kicks")
    add(Effort.HARD, "Legs", "Jumping Lunges")
    add(Effort.HARD, "Shoulders", "Pike Push-Ups")
    add(Effort.HARD, "Core", "Plank Shoulder Taps")
    add(Effort.HARD, "Arms", "Diamond Push-Ups")
    add(Effort.HARD, "Arms", "Floor Dips")
    add(Effort.HARD, "Core", "Leg Raises")
    add(Effort.HARD, "Core", "Russian Twists")
}

/** Spoken cue with [left] seconds to go in a [total] second set; null for silence. */
fun timerCue(left: Int, total: Int): String? = when {
    left >= total || left <= 0 -> null
    left == 20 || left == 10 || left == 5 -> "$left seconds left"
    left <= 3 -> "$left"
    else -> null
}
