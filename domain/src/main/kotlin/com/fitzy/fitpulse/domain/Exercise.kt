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
