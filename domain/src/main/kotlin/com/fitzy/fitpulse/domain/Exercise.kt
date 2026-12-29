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
    "Seated Marching", "Seated Toe Taps", "Seated Heel Taps", "Seated Ankle Circles",
    "Seated Ankle Pumps", "Seated Knee Squeezes", "Seated Hip Openers", "Seated Side Steps",
    "Seated Arm Raises", "Seated Front Raises", "Seated Shoulder Press", "Seated Punches",
    "Seated Bicep Curls", "Seated Triceps Extensions", "Seated Arm Crosses", "Seated Chest Press",
    "Seated Side Bends", "Seated Forward Fold", "Seated Backbend", "Seated Shoulder Rolls",
    "Chin Tucks", "Neck Nods", "Finger Spreads", "Seated Calf Stretch", "Marching on the Spot",
    "Step Touches", "Heel Digs", "Toe Taps", "Weight Shifts", "Hip Circles", "Standing Torso Twists",
    "Standing Knee Raises", "Standing Hamstring Curls", "Standing Leg Swings", "Standing Back Kicks",
    "Mini Squats", "Standing Arm Swings", "Standing Side Reaches", "Standing Chest Opener",
    "Wall Calf Stretch", "Wall Angels", "Shoulder Blade Squeezes",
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
    add(
        Effort.LIGHT, "Legs",
        "Seated Marching", "Seated Heel Taps", "Seated Knee Squeezes", "Seated Hip Openers",
        "Seated Side Steps", "Step Touches", "Heel Digs", "Toe Taps", "Weight Shifts",
        "Standing Hamstring Curls", "Standing Leg Swings", "Mini Squats",
    )
    add(
        Effort.LIGHT, "Calves",
        "Seated Toe Taps", "Seated Ankle Circles", "Seated Ankle Pumps", "Seated Calf Stretch",
        "Wall Calf Stretch",
    )
    add(
        Effort.LIGHT, "Shoulders",
        "Seated Arm Raises", "Seated Front Raises", "Seated Shoulder Press", "Seated Shoulder Rolls",
        "Standing Arm Swings",
    )
    add(
        Effort.LIGHT, "Arms",
        "Seated Punches", "Seated Bicep Curls", "Seated Triceps Extensions", "Finger Spreads",
    )
    add(
        Effort.LIGHT, "Chest",
        "Seated Arm Crosses", "Seated Chest Press", "Standing Chest Opener",
    )
    add(
        Effort.LIGHT, "Core",
        "Seated Side Bends", "Hip Circles", "Standing Torso Twists", "Standing Knee Raises",
        "Standing Side Reaches",
    )
    add(
        Effort.LIGHT, "Back and neck",
        "Seated Forward Fold", "Seated Backbend", "Chin Tucks", "Neck Nods", "Wall Angels",
        "Shoulder Blade Squeezes",
    )
    add(
        Effort.LIGHT, "Full body",
        "Marching on the Spot",
    )
    add(
        Effort.LIGHT, "Glutes",
        "Standing Back Kicks",
    )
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

// MET values from the 2024 Adult Compendium of Physical Activities (pacompendium.com).
// Each move takes the closest listed activity, so the figures are estimates.
private val mets: Map<String, Double> = buildMap {
    fun add(met: Double, vararg names: String) = names.forEach { put(it, met) }
    // 02101 stretching, mild
    add(
        2.3, "Desk Stretches", "Doorway Chest Stretch", "Neck Side Tilts", "Neck Turns", "Shoulder Shrugs",
        "Seated Overhead Reach", "Seated Chest Opener", "Seated Spinal Twist", "Wrist Circles", "Seated Cat Cow",
        "Seated Hamstring Stretch",
    )
    // 02024 calisthenics (plank, curl ups), light effort
    add(
        2.8, "Arm Circles", "Standing Calf Raises", "Glute Bridges", "Seated Leg Extensions", "Seated Calf Raises",
        "Seated Knee Lifts", "Plank Holds", "Side Planks", "Wall Sits",
    )
    // 02140 seated exercise video, light effort
    add(
        2.5,
        "Seated Marching", "Seated Toe Taps", "Seated Heel Taps", "Seated Ankle Circles",
        "Seated Ankle Pumps", "Seated Knee Squeezes", "Seated Hip Openers", "Seated Side Steps",
        "Seated Arm Raises", "Seated Front Raises", "Seated Shoulder Press", "Seated Punches",
        "Seated Bicep Curls", "Seated Triceps Extensions", "Seated Arm Crosses", "Seated Chest Press",
        "Seated Side Bends", "Seated Shoulder Rolls",
    )
    // 02101 stretching, mild
    add(
        2.3,
        "Seated Forward Fold", "Seated Backbend", "Chin Tucks", "Neck Nods", "Finger Spreads",
        "Seated Calf Stretch", "Standing Chest Opener", "Wall Calf Stretch", "Shoulder Blade Squeezes",
    )
    // 02024 calisthenics, light effort
    add(
        2.8,
        "Marching on the Spot", "Step Touches", "Heel Digs", "Toe Taps", "Weight Shifts", "Hip Circles",
        "Standing Torso Twists", "Standing Knee Raises", "Standing Hamstring Curls", "Standing Leg Swings",
        "Standing Back Kicks", "Mini Squats", "Standing Arm Swings", "Standing Side Reaches",
        "Wall Angels",
    )
    // 02340 sit to stand, 6 to 12 times a minute
    add(2.8, "Sit to Stand")
    // 02030 calisthenics, light or moderate (back exercises, floor work)
    add(
        3.5, "Good Mornings", "Standing Marches", "Side Leg Raises", "Standing Side Bends", "Donkey Kicks",
        "Bird Dog", "Dead Bug", "Superman",
    )
    // 02022 calisthenics (push-ups, sit-ups, lunges), moderate effort
    add(
        3.8, "Chair Dips", "Bodyweight Squats", "Lunges", "Reverse Lunges", "Desk Push-Ups", "Wall Push-Ups",
        "Bicycle Crunches", "Leg Raises", "Russian Twists",
    )
    // 02020 calisthenics (push-ups, jumping jacks, burpees), vigorous effort
    add(
        7.5, "Jumping Jacks", "High Knees", "Mountain Climbers", "Push-Ups", "Squat Jumps", "Burpees", "Skaters",
        "Butt Kicks", "Jumping Lunges", "Pike Push-Ups", "Plank Shoulder Taps", "Diamond Push-Ups", "Floor Dips",
    )
}

/** Estimated calories for [seconds] of a move at [kg] body weight; null for an unknown move. */
fun exerciseKcal(name: String, kg: Double, seconds: Int = 30): Double? =
    mets[name]?.let { it * 3.5 * kg / 200 * seconds / 60 }

/** True for the Light moves that burn the most among Light moves. */
fun topLightBurner(name: String): Boolean =
    exerciseCategories[name]?.effort == Effort.LIGHT &&
        mets[name] == exerciseCategories.filterValues { it.effort == Effort.LIGHT }.keys.maxOf { mets.getValue(it) }
