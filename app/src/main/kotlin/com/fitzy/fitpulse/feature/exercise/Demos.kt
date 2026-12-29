package com.fitzy.fitpulse.feature.exercise

import com.fitzy.fitpulse.ui.theme.Emerald
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Arrangement
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import com.fitzy.fitpulse.ui.theme.Tile
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.Alignment
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.material3.Text
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.fitzy.fitpulse.ui.theme.Amber
import com.fitzy.fitpulse.ui.theme.Ink
import com.fitzy.fitpulse.ui.theme.Muted

/** Highlighted part of the figure. */
enum class Part { TORSO, ARMS, THIGHS, SHINS }

/**
 * A pose is 11 points on a 100 x 100 grid, as x y pairs: head, neck, hip,
 * left elbow, left hand, right elbow, right hand, left knee, left foot, right knee, right foot.
 */
class Demo(
    val muscles: String,
    val parts: Set<Part>,
    val steps: List<String>,
    val from: String,
    val to: String,
    val props: String = "",
    /** One full rep, out and back. */
    val periodMillis: Int = 2400,
    val cues: Pair<String, String> = "Down" to "Up",
    /** Seen from the front, so neither side is further away. */
    val front: Boolean = false,
    /** Radius the hands circle, on the pose grid. */
    val orbit: Float = 0f,
    /** Pose halfway, where a straight blend would look wrong. */
    val mid: String = "",
    /** Which way the toes point in a side view: 1 right, -1 left, 0 no feet drawn. */
    val facing: Int = 0,
    /** A position to keep still in, so there is no start and finish to compare. */
    val hold: Boolean = false,
)

private fun points(pose: String) = pose.trim().split(Regex("\\s+")).map(String::toFloat).chunked(2) { Offset(it[0], it[1]) }

private const val STAND = "50 16 50 27 50 55 41 40 39 53 59 40 61 53 45 73 43 92 55 73 57 92"

val demos: Map<String, Demo> = mapOf(
    "Wall Sits" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Lean your back flat against a wall.", "Slide down until your thighs are level.", "Keep knees above ankles and breathe."),
        "33 32 33 42 33 68 38 54 46 66 38 54 46 66 55 70 55 92 58 70 58 92",
        "33 33 33 43 33 69 38 55 46 67 38 55 46 67 55 70 55 92 58 70 58 92",
        "28 10 28 92",
        periodMillis = 5000, cues = "Breathe in" to "Breathe out", facing = 1, hold = true,
    ),
    "Jumping Jacks" to Demo(
        "Calves, shoulders, heart", setOf(Part.SHINS, Part.ARMS),
        listOf("Stand tall, arms by your sides.", "Jump your feet apart and raise your arms overhead.", "Jump back and land softly."),
        STAND, "50 14 50 25 50 53 37 16 45 5 63 16 55 5 39 70 29 90 61 70 71 90",
        periodMillis = 1375, cues = "Out" to "In", front = true,
    ),
    "Desk Stretches" to Demo(
        "Upper back, neck", setOf(Part.TORSO, Part.ARMS),
        listOf("Sit upright on a chair.", "Reach both arms overhead.", "Lean gently to one side, then the other."),
        "37 25 41 35 50 63 30 24 30 9 50 23 40 8 39 68 38 92 61 68 62 92",
        "63 25 59 35 50 63 50 23 60 8 70 24 70 9 39 68 38 92 61 68 62 92",
        "30 67 70 67 33 67 33 92 67 67 67 92",
        periodMillis = 5000, cues = "Lean right" to "Lean left", front = true,
    ),
    "Bodyweight Squats" to Demo(
        "Quads, glutes, core", setOf(Part.THIGHS, Part.TORSO),
        listOf("Stand with feet shoulder-width apart.", "Push your hips back and bend your knees.", "Keep your chest up and drive through your heels."),
        "50 16 50 27 50 55 60 36 70 40 60 36 70 40 50 73 50 92 53 73 53 92",
        "52 34 48 44 34 68 60 50 72 48 60 50 72 48 57 70 50 92 60 70 53 92",
        periodMillis = 3250, facing = 1,
    ),
    "High Knees" to Demo(
        "Hip flexors, core, calves", setOf(Part.THIGHS, Part.TORSO),
        listOf("Stand tall.", "Drive one knee up to hip height, then the other.", "Pump your arms and stay on the balls of your feet."),
        "50 16 50 27 50 55 58 40 66 32 42 40 38 52 68 55 66 73 48 73 46 92",
        "50 16 50 27 50 55 42 40 38 52 58 40 66 32 48 73 46 92 68 55 66 73",
        periodMillis = 1125, cues = "Left" to "Right", mid = STAND, facing = 1,
    ),
    "Chair Dips" to Demo(
        "Triceps, shoulders", setOf(Part.ARMS),
        listOf("Use a sturdy chair that cannot slide.", "Grip the front edge and move your hips off it.", "Bend your elbows to about a right angle, then press up."),
        "40 28 41 38 42 62 33 50 32 62 33 50 32 62 64 68 80 90 66 70 82 90",
        "40 40 41 50 43 76 24 56 32 62 24 56 32 62 66 74 80 90 68 76 82 90",
        "12 62 34 62 14 62 14 92 32 62 32 92 14 34 14 62",
        periodMillis = 3000, facing = 1,
    ),
    "Plank Holds" to Demo(
        "Core, shoulders", setOf(Part.TORSO),
        listOf("Rest on your forearms, elbows under shoulders.", "Keep a straight line from head to heels.", "Squeeze your glutes and keep breathing."),
        "18 64 28 68 56 74 28 86 16 86 30 86 18 86 72 79 88 86 74 80 90 86",
        "18 63 28 67 56 73 28 86 16 86 30 86 18 86 72 78 88 86 74 79 90 86",
        periodMillis = 5000, cues = "Breathe in" to "Breathe out", hold = true,
    ),
    "Glute Bridges" to Demo(
        "Glutes, hamstrings", setOf(Part.THIGHS, Part.TORSO),
        listOf("Lie on your back, knees bent, feet flat.", "Lift your hips until shoulders and knees line up.", "Lower slowly."),
        "14 82 24 84 50 86 34 88 46 88 34 88 46 88 66 66 72 88 68 67 75 88",
        "14 82 24 84 49 66 34 88 46 88 34 88 46 88 68 62 72 88 70 63 75 88",
        periodMillis = 3250, cues = "Lift" to "Lower",
    ),
    "Mountain Climbers" to Demo(
        "Core, hip flexors, shoulders", setOf(Part.TORSO, Part.THIGHS),
        listOf("Start in a high plank.", "Drive one knee toward your chest.", "Switch legs quickly with your hips low."),
        "20 46 29 52 56 64 29 70 29 88 31 70 31 88 46 78 56 84 72 74 88 86",
        "20 46 29 52 56 64 29 70 29 88 31 70 31 88 72 74 88 86 46 78 56 84",
        periodMillis = 1125, cues = "Switch" to "Switch",
    ),
    "Arm Circles" to Demo(
        "Shoulders, upper back", setOf(Part.ARMS),
        listOf("Stand with arms straight out to the sides.", "Draw small circles, then bigger ones.", "Reverse direction halfway."),
        "50 16 50 27 50 55 36 27 22 27 64 27 78 27 45 73 43 92 55 73 57 92",
        "50 16 50 27 50 55 36 27 22 27 64 27 78 27 45 73 43 92 55 73 57 92",
        periodMillis = 1750, cues = "Circle" to "Circle", front = true, orbit = 9f,
    ),
    "Standing Calf Raises" to Demo(
        "Calves", setOf(Part.SHINS),
        listOf("Stand tall, holding a wall if needed.", "Rise onto the balls of your feet.", "Pause, then lower slowly."),
        "47 17 47 28 47 56 48 42 50 55 46 42 45 55 48 74 47 92 50 74 51 92",
        "47 6 47 17 47 45 48 31 50 44 46 31 45 44 48 63 49 80 50 63 53 80",
        periodMillis = 3000, cues = "Rise" to "Lower", facing = 1,
    ),
    "Lunges" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Step one foot forward.", "Lower until both knees are near right angles.", "Push back up and swap sides."),
        "50 16 50 27 50 55 44 40 46 53 56 40 54 53 60 73 68 92 40 73 30 90",
        "50 32 50 43 50 70 44 56 46 68 56 56 54 68 70 70 70 92 44 88 26 90",
        periodMillis = 3500, facing = 1,
    ),
    "Side Planks" to Demo(
        "Obliques, core", setOf(Part.TORSO),
        listOf("Lie on your side, elbow under your shoulder.", "Lift your hips into a straight line.", "Hold, then change sides."),
        "22 56 30 63 54 82 28 86 40 86 34 48 38 34 72 85 88 88 73 87 90 90",
        "22 52 30 60 55 72 28 86 40 86 32 42 32 26 72 79 88 86 73 81 90 88",
        periodMillis = 5000, cues = "Breathe in" to "Breathe out", hold = true,
    ),
    "Bicycle Crunches" to Demo(
        "Core, obliques", setOf(Part.TORSO, Part.THIGHS),
        listOf("Lie back with hands behind your head.", "Bring one elbow toward the opposite knee.", "Extend the other leg and switch with control."),
        "24 64 32 70 52 84 40 60 26 58 34 58 24 58 52 62 68 68 72 76 90 72",
        "24 64 32 70 52 84 34 58 24 58 40 60 26 58 72 76 90 72 52 62 68 68",
        periodMillis = 2000, cues = "Twist" to "Switch",
    ),
    "Doorway Chest Stretch" to Demo(
        "Chest, shoulders", setOf(Part.ARMS, Part.TORSO),
        listOf("Stand in a doorway, forearms on the frame.", "Step one foot forward.", "Lean through until your chest stretches. Do not force it."),
        "44 18 44 29 45 56 32 34 30 20 34 36 32 22 52 73 56 92 40 74 36 92",
        "54 20 52 31 49 57 34 32 30 20 36 34 32 22 62 73 62 92 42 75 36 92",
        "28 8 28 92",
        periodMillis = 5000, cues = "Lean" to "Ease off",
    ),
    "Neck Side Tilts" to Demo(
        "Neck", setOf(Part.TORSO),
        listOf("Sit tall with shoulders relaxed.", "Tip one ear toward that shoulder.", "Return, then tip to the other side."),
        "42 26 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        "58 26 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        periodMillis = 4000, cues = "Right" to "Left", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Neck Turns" to Demo(
        "Neck", setOf(Part.TORSO),
        listOf("Sit tall and look ahead.", "Turn your head to look over one shoulder.", "Turn slowly to the other side."),
        "45 23 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        "55 23 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        periodMillis = 4000, cues = "Right" to "Left", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Shoulder Shrugs" to Demo(
        "Shoulders, upper back", setOf(Part.ARMS),
        listOf("Sit tall with arms hanging.", "Lift your shoulders toward your ears.", "Lower them and relax."),
        "50 24 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        "50 21 50 28 50 63 39 39 40 52 61 39 60 52 39 68 38 92 61 68 62 92",
        periodMillis = 2000, cues = "Up" to "Down", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Seated Overhead Reach" to Demo(
        "Shoulders, sides", setOf(Part.ARMS, Part.TORSO),
        listOf("Sit tall on a chair.", "Reach both hands to the ceiling.", "Lower them with control."),
        "50 24 50 34 50 63 40 47 41 60 60 47 59 60 39 68 38 92 61 68 62 92",
        "50 24 50 34 50 63 40 20 43 6 60 20 57 6 39 68 38 92 61 68 62 92",
        periodMillis = 3000, cues = "Reach" to "Lower", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Seated Chest Opener" to Demo(
        "Chest, shoulders", setOf(Part.ARMS, Part.TORSO),
        listOf("Sit tall and bend your elbows in front of you.", "Draw your elbows out and back.", "Squeeze your shoulder blades, then return."),
        "50 24 50 34 50 63 44 48 47 36 56 48 53 36 39 68 38 92 61 68 62 92",
        "50 24 50 34 50 63 28 38 26 24 72 38 74 24 39 68 38 92 61 68 62 92",
        periodMillis = 3000, cues = "Open" to "Close", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Seated Spinal Twist" to Demo(
        "Spine, obliques", setOf(Part.TORSO),
        listOf("Sit tall with arms crossed on your chest.", "Turn your upper body to one side.", "Come back and turn the other way."),
        "46 24 50 34 50 63 34 46 46 44 52 50 40 44 39 68 38 92 61 68 62 92",
        "54 24 50 34 50 63 48 50 60 44 66 46 54 44 39 68 38 92 61 68 62 92",
        periodMillis = 4000, cues = "Right" to "Left", front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Wrist Circles" to Demo(
        "Wrists, forearms", setOf(Part.ARMS),
        listOf("Hold your arms out with elbows soft.", "Circle your hands slowly.", "Change direction halfway."),
        "50 24 50 34 50 63 34 44 24 38 66 44 76 38 39 68 38 92 61 68 62 92",
        "50 24 50 34 50 63 34 44 24 38 66 44 76 38 39 68 38 92 61 68 62 92",
        periodMillis = 1800, cues = "Circle" to "Circle", orbit = 5f, front = true, props = "30 67 70 67 33 67 33 92 67 67 67 92",
    ),
    "Seated Leg Extensions" to Demo(
        "Quads", setOf(Part.THIGHS, Part.SHINS),
        listOf("Sit back on your chair.", "Straighten one knee until the leg is level.", "Lower slowly, then swap legs."),
        "42 24 42 35 42 63 45 49 55 61 43 49 53 61 64 65 64 92 66 65 66 92",
        "42 24 42 35 42 63 45 49 55 61 43 49 53 61 64 65 90 62 66 65 66 92",
        periodMillis = 2400, cues = "Straighten" to "Lower", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Seated Calf Raises" to Demo(
        "Calves", setOf(Part.SHINS),
        listOf("Sit with feet flat on the floor.", "Lift your heels as high as you can.", "Lower them slowly."),
        "42 24 42 35 42 63 45 49 55 61 43 49 53 61 64 65 64 92 66 65 66 92",
        "42 24 42 35 42 63 45 49 55 61 43 49 53 61 64 58 64 82 66 58 66 82",
        periodMillis = 1800, cues = "Rise" to "Lower", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Seated Knee Lifts" to Demo(
        "Core, hip flexors", setOf(Part.THIGHS, Part.TORSO),
        listOf("Sit tall and hold the chair edge.", "Lift one knee toward your chest.", "Lower it and repeat."),
        "42 24 42 35 42 63 40 50 46 64 38 50 44 64 64 65 64 92 66 65 66 92",
        "42 24 42 35 42 63 40 50 46 64 38 50 44 64 62 48 64 74 66 65 66 92",
        periodMillis = 2000, cues = "Lift" to "Lower", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Seated Cat Cow" to Demo(
        "Spine", setOf(Part.TORSO),
        listOf("Sit with hands on your knees.", "Round your back and tuck your chin.", "Then lift your chest and look forward."),
        "52 32 46 40 42 63 52 52 62 62 50 52 60 62 64 65 64 92 66 65 66 92",
        "36 20 40 32 42 63 46 48 62 62 44 48 60 62 64 65 64 92 66 65 66 92",
        periodMillis = 4000, cues = "Lift" to "Round", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Seated Hamstring Stretch" to Demo(
        "Hamstrings", setOf(Part.THIGHS, Part.TORSO),
        listOf("Sit near the chair edge with one leg straight.", "Hinge forward from your hips.", "Hold briefly, then sit up."),
        "42 24 42 35 42 63 45 49 55 61 43 49 53 61 64 74 84 90 66 65 66 92",
        "60 36 54 44 42 63 62 56 72 70 60 56 70 70 64 74 84 90 66 65 66 92",
        periodMillis = 4000, cues = "Lean" to "Sit up", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Desk Push-Ups" to Demo(
        "Chest, triceps", setOf(Part.ARMS, Part.TORSO),
        listOf("Put your hands on a sturdy desk that cannot slide.", "Lower your chest toward the edge.", "Press back up with a straight body."),
        "45 20 41 30 33 57 52 40 66 52 50 40 64 52 27 74 20 92 29 74 22 92",
        "58 30 52 39 39 62 52 55 66 52 50 55 64 52 30 77 20 92 32 77 22 92",
        periodMillis = 2400, cues = "Down" to "Up", props = "62 54 92 54 68 54 68 92 88 54 88 92",
    ),
    "Wall Push-Ups" to Demo(
        "Chest, shoulders", setOf(Part.ARMS, Part.TORSO),
        listOf("Stand an arm's length from a wall.", "Bend your elbows to bring your chest in.", "Push back to the start."),
        "47 18 45 28 39 55 58 30 72 29 56 30 70 29 35 73 31 92 37 73 33 92",
        "62 22 58 31 46 56 56 45 72 29 54 45 70 29 39 74 31 92 41 74 33 92",
        periodMillis = 2400, cues = "In" to "Out", props = "74 8 74 92",
    ),
    "Sit to Stand" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Sit near the front of a sturdy chair.", "Stand up through your heels.", "Sit back down slowly."),
        "48 26 46 36 42 63 56 44 68 44 54 44 66 44 64 65 64 92 66 65 66 92",
        "62 17 62 28 62 56 68 40 78 44 66 40 76 44 63 74 64 92 65 74 66 92",
        periodMillis = 3000, cues = "Stand" to "Sit", facing = 1, props = "30 66 52 66 32 66 32 92 50 66 50 92 30 38 32 66",
    ),
    "Good Mornings" to Demo(
        "Lower back, hamstrings", setOf(Part.TORSO, Part.THIGHS),
        listOf("Stand with hands behind your head.", "Push your hips back and tip your chest forward.", "Keep your back flat and stand up again."),
        "50 17 50 28 50 56 58 26 52 18 56 26 48 18 50 74 50 92 52 74 52 92",
        "72 38 63 42 40 54 70 34 66 36 68 34 64 36 47 73 50 92 49 73 52 92",
        periodMillis = 2800, cues = "Hinge" to "Stand", facing = 1,
    ),
    "Reverse Lunges" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Stand tall with feet together.", "Step one foot back and lower.", "Push back to standing and swap."),
        "50 17 50 28 50 56 51 42 52 55 49 42 48 55 50 74 50 92 52 74 52 92",
        "52 30 52 41 52 68 56 54 54 66 48 54 50 66 70 70 70 92 42 88 26 90",
        periodMillis = 2800, cues = "Down" to "Up", facing = 1,
    ),
    "Standing Marches" to Demo(
        "Hips, core", setOf(Part.THIGHS),
        listOf("Stand tall.", "Lift one knee to hip height.", "Set it down and lift the other."),
        "50 17 50 28 50 56 51 42 52 55 58 40 66 32 68 56 66 74 52 74 52 92",
        "50 17 50 28 50 56 58 40 66 32 49 42 48 55 50 74 50 92 70 56 68 74",
        periodMillis = 1600, cues = "Left" to "Right", mid = "50 17 50 28 50 56 51 42 52 55 49 42 48 55 50 74 50 92 52 74 52 92", facing = 1,
    ),
    "Side Leg Raises" to Demo(
        "Outer hips", setOf(Part.THIGHS),
        listOf("Stand tall, holding a chair or wall.", "Lift one straight leg out to the side.", "Lower it without leaning."),
        "50 16 50 27 50 55 41 40 39 53 59 40 61 53 45 73 43 92 55 73 57 92",
        "50 16 50 27 50 55 41 40 39 53 59 40 61 53 45 73 43 92 68 70 82 84",
        periodMillis = 2200, cues = "Lift" to "Lower", front = true,
    ),
    "Standing Side Bends" to Demo(
        "Obliques", setOf(Part.TORSO),
        listOf("Stand with hands behind your head.", "Bend to one side from the waist.", "Come up and bend the other way."),
        "36 20 40 30 50 55 28 30 34 20 50 34 44 22 45 73 43 92 55 73 57 92",
        "64 20 60 30 50 55 50 34 56 22 72 30 66 20 45 73 43 92 55 73 57 92",
        periodMillis = 3000, cues = "Right" to "Left", front = true,
    ),
    "Donkey Kicks" to Demo(
        "Glutes", setOf(Part.THIGHS),
        listOf("Start on hands and knees.", "Kick one heel up toward the ceiling.", "Lower and repeat, then swap."),
        "20 54 30 60 62 62 30 74 30 88 32 74 32 88 62 88 80 89 64 88 82 89",
        "20 54 30 60 62 62 30 74 30 88 32 74 32 88 78 48 78 28 64 88 82 89",
        periodMillis = 2200, cues = "Kick" to "Lower",
    ),
    "Bird Dog" to Demo(
        "Core, lower back", setOf(Part.TORSO),
        listOf("Start on hands and knees.", "Reach one arm and the opposite leg out long.", "Return and swap sides."),
        "20 54 30 60 62 62 30 74 30 88 32 74 32 88 62 88 80 89 64 88 82 89",
        "20 54 30 60 62 62 18 56 6 52 32 74 32 88 62 88 80 89 78 58 94 56",
        periodMillis = 3000, cues = "Reach" to "Return",
    ),
    "Dead Bug" to Demo(
        "Deep core", setOf(Part.TORSO),
        listOf("Lie on your back, arms up and knees bent.", "Lower one arm and the opposite leg.", "Return and swap sides."),
        "14 82 24 85 52 86 26 70 26 54 28 70 28 54 54 62 74 62 56 62 76 62",
        "14 82 24 85 52 86 14 72 4 68 28 70 28 54 54 62 74 62 70 76 88 80",
        periodMillis = 3000, cues = "Extend" to "Return",
    ),
    "Superman" to Demo(
        "Lower back, glutes", setOf(Part.TORSO),
        listOf("Lie face down with arms ahead.", "Lift your chest, arms and legs a little.", "Lower gently."),
        "26 84 36 86 62 87 22 87 8 88 24 87 10 88 76 87 92 88 78 87 94 88",
        "26 70 36 76 62 87 22 72 8 66 24 72 10 66 76 82 92 72 78 82 94 72",
        periodMillis = 2600, cues = "Lift" to "Lower",
    ),
    "Push-Ups" to Demo(
        "Chest, triceps, core", setOf(Part.ARMS, Part.TORSO),
        listOf("Start in a high plank.", "Lower your chest toward the floor.", "Press up with a straight body."),
        "18 52 28 58 58 68 28 73 28 88 30 73 30 88 74 77 90 87 76 77 92 87",
        "18 72 28 76 58 80 40 76 30 88 42 76 32 88 74 84 90 88 76 84 92 88",
        periodMillis = 2200, cues = "Down" to "Up",
    ),
    "Squat Jumps" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Squat with your hips back.", "Jump straight up.", "Land softly and sink into the next squat."),
        "52 34 48 44 34 68 44 56 40 66 42 56 38 66 57 70 50 92 60 70 53 92",
        "50 6 50 17 50 45 52 16 54 3 48 16 46 3 50 63 50 81 52 63 52 81",
        periodMillis = 1400, cues = "Jump" to "Land", facing = 1,
    ),
    "Burpees" to Demo(
        "Whole body", setOf(Part.THIGHS, Part.ARMS, Part.TORSO),
        listOf("Squat and put your hands on the floor.", "Jump your feet back to a plank.", "Jump them in and stand up with a hop."),
        "50 8 50 19 50 47 52 18 54 5 48 18 46 5 50 65 50 84 52 65 52 84",
        "18 52 28 58 58 68 28 73 28 88 30 73 30 88 74 77 90 87 76 77 92 87",
        periodMillis = 2600, cues = "Drop" to "Jump up", mid = "62 46 56 54 36 68 60 70 62 88 58 70 60 88 56 72 46 90 58 72 48 90",
    ),
    "Skaters" to Demo(
        "Glutes, thighs", setOf(Part.THIGHS),
        listOf("Stand on one leg with a soft knee.", "Hop sideways to the other leg.", "Keep hopping side to side."),
        "32 24 34 34 34 60 24 44 30 56 46 42 56 46 30 76 30 92 46 72 56 80",
        "68 24 66 34 66 60 54 42 44 46 76 44 70 56 54 72 44 80 70 76 70 92",
        periodMillis = 1400, cues = "Hop right" to "Hop left", front = true,
    ),
    "Butt Kicks" to Demo(
        "Hamstrings", setOf(Part.SHINS),
        listOf("Jog on the spot.", "Kick each heel up toward your seat.", "Stay light on your feet."),
        "50 17 50 28 50 56 51 42 52 55 58 40 66 34 48 74 32 66 52 74 52 92",
        "50 17 50 28 50 56 58 40 66 34 49 42 48 55 50 74 50 92 50 74 34 66",
        periodMillis = 900, cues = "Left" to "Right", mid = "50 17 50 28 50 56 51 42 52 55 49 42 48 55 50 74 50 92 52 74 52 92", facing = 1,
    ),
    "Jumping Lunges" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Start in a lunge.", "Jump and switch your legs in the air.", "Land softly in the next lunge."),
        "50 32 50 43 50 70 56 54 62 46 44 54 38 62 70 70 70 92 44 88 26 90",
        "50 32 50 43 50 70 44 54 38 62 56 54 62 46 44 88 26 90 70 70 70 92",
        periodMillis = 1600, cues = "Switch" to "Switch", mid = "50 8 50 19 50 47 56 30 60 20 44 30 40 20 56 64 58 82 44 64 40 82", facing = 1,
    ),
    "Pike Push-Ups" to Demo(
        "Shoulders, triceps", setOf(Part.ARMS),
        listOf("Make an upside-down V with your hips high.", "Bend your elbows to lower your head.", "Press back up."),
        "34 66 38 56 54 30 32 72 26 88 34 72 28 88 70 58 82 88 72 58 84 88",
        "24 80 32 70 54 36 40 80 26 88 42 80 28 88 70 61 82 88 72 61 84 88",
        periodMillis = 2400, cues = "Down" to "Up",
    ),
    "Plank Shoulder Taps" to Demo(
        "Core, shoulders", setOf(Part.TORSO, Part.ARMS),
        listOf("Start in a high plank, feet wide.", "Tap one hand to the opposite shoulder.", "Set it down and swap, keeping hips still."),
        "18 52 28 58 58 68 40 66 30 58 30 73 30 88 74 77 90 87 76 77 92 87",
        "18 52 28 58 58 68 28 73 28 88 42 66 32 58 74 77 90 87 76 77 92 87",
        periodMillis = 1600, cues = "Tap" to "Tap", mid = "18 52 28 58 58 68 28 73 28 88 30 73 30 88 74 77 90 87 76 77 92 87",
    ),
    "Diamond Push-Ups" to Demo(
        "Triceps, chest", setOf(Part.ARMS),
        listOf("Start in a plank, hands close under your chest.", "Lower with elbows tucked in.", "Press back up."),
        "18 52 28 58 58 68 32 73 34 88 34 73 36 88 74 77 90 87 76 77 92 87",
        "18 72 28 76 58 80 46 80 34 88 48 80 36 88 74 84 90 88 76 84 92 88",
        periodMillis = 2400, cues = "Down" to "Up",
    ),
    "Floor Dips" to Demo(
        "Triceps", setOf(Part.ARMS),
        listOf("Sit with hands behind you, fingers forward.", "Lift your hips, then bend your elbows.", "Press until your arms are straight."),
        "28 52 30 62 46 72 24 76 22 89 26 76 24 89 62 60 74 89 64 60 76 89",
        "24 64 26 74 46 84 14 76 22 89 16 76 24 89 62 66 74 89 64 66 76 89",
        periodMillis = 2200, cues = "Down" to "Up",
    ),
    "Leg Raises" to Demo(
        "Lower abs", setOf(Part.TORSO, Part.THIGHS),
        listOf("Lie on your back with legs straight.", "Lift both legs toward the ceiling.", "Lower slowly without arching your back."),
        "14 82 24 85 52 86 36 88 48 89 38 88 50 89 70 85 90 82 72 85 92 82",
        "14 82 24 85 52 86 36 88 48 89 38 88 50 89 55 66 58 46 57 66 60 46",
        periodMillis = 2800, cues = "Lift" to "Lower",
    ),
    "Russian Twists" to Demo(
        "Obliques", setOf(Part.TORSO, Part.ARMS),
        listOf("Sit, lean back and lift your feet slightly.", "Rotate your hands to one hip.", "Rotate across to the other."),
        "36 46 40 56 50 82 46 66 58 62 44 68 56 64 68 64 82 76 70 66 84 78",
        "36 46 40 56 50 82 36 72 46 80 34 74 44 82 68 64 82 76 70 66 84 78",
        periodMillis = 1800, cues = "Twist" to "Twist",
    ),
) + lightDemos

/** How far from `from` to `to` at this point of the rep: eases out and back. */
internal fun repProgress(phase: Float): Float {
    // Rest briefly at each end so both positions can be read.
    val half = if (phase < 0.5f) phase * 2 else (1 - phase) * 2
    val x = ((half - 0.15f) / 0.7f).coerceIn(0f, 1f)
    return x * x * (3 - 2 * x)
}

/** The pose on the 100 x 100 grid at this point of the rep. */
internal fun Demo.pose(phase: Float): List<Offset> {
    val t = repProgress(phase)
    val (start, end, part) = when {
        mid.isEmpty() -> Triple(from, to, t)
        t < 0.5f -> Triple(from, mid, t * 2)
        else -> Triple(mid, to, t * 2 - 1)
    }
    val points = points(start).zip(points(end)) { a, b -> a + (b - a) * part }
    if (orbit == 0f) return points
    val angle = 2 * PI.toFloat() * phase
    return points.mapIndexed { i, p ->
        // Elbows travel half as far as hands; the left arm mirrors the right.
        val radius = when (i) {
            3, 5 -> orbit / 2
            4, 6 -> orbit
            else -> return@mapIndexed p
        }
        val side = if (i < 5) -1f else 1f
        p + Offset(side * radius * cos(angle), radius * sin(angle))
    }
}

/**
 * The demo is instruction, not decoration, so it runs on real frame time and still moves when the
 * phone removes animations. Tap to pause.
 */
@Composable
fun DemoFigure(name: String, demo: Demo, modifier: Modifier = Modifier) {
    var paused by remember(name) { mutableStateOf(false) }
    var phase by remember(name) { mutableFloatStateOf(0f) }
    LaunchedEffect(name, paused) {
        if (paused) return@LaunchedEffect
        var last = withInfiniteAnimationFrameMillis { it }
        while (true) {
            val now = withInfiniteAnimationFrameMillis { it }
            phase = (phase + (now - last) / demo.periodMillis.toFloat()) % 1f
            last = now
        }
    }
    Column(
        modifier.clickable(onClickLabel = if (paused) "Play demo" else "Pause demo") { paused = !paused },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Figure(demo, { phase }, false, Modifier.fillMaxWidth().aspectRatio(1.4f).semantics { contentDescription = "Animated demo of $name" })
        val cue = if (demo.hold) "Hold still" else if (phase < 0.5f) demo.cues.first else demo.cues.second
        Text(if (paused) "Paused. Tap to play" else cue, style = MaterialTheme.typography.titleMedium, color = Muted)
        if (!demo.hold) KeyPoses(demo)
    }
}

/** The two ends of the rep side by side; arrows show what moves. */
@Composable
private fun KeyPoses(demo: Demo) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("1. Start" to 0f, "2. Move" to 0.5f).forEach { (label, phase) ->
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                // An orbit ends where it starts half a turn apart, so its arrow is the circle.
                Figure(demo, { if (demo.orbit > 0f) 0.25f else phase }, phase > 0f, Modifier.fillMaxWidth().aspectRatio(1.2f))
                Text(label, style = MaterialTheme.typography.labelLarge, color = Muted)
            }
        }
    }
}

/** Still pose for list rows; the row text names the exercise. */
@Composable
fun DemoThumbnail(demo: Demo, modifier: Modifier = Modifier) = Figure(demo, { 0.5f }, false, modifier)

/** Joints that travel furthest between the two ends, at most two that are apart from each other. */
private fun Demo.movers(): List<Pair<Offset, Offset>> {
    val start = points(from)
    val end = points(to)
    val chosen = mutableListOf<Int>()
    listOf(0, 2, 4, 6, 8, 10).sortedByDescending { (end[it] - start[it]).getDistance() }.forEach { i ->
        if (chosen.size < 2 && (end[i] - start[i]).getDistance() > 6f && chosen.all { (end[it] - end[i]).getDistance() > 14f }) chosen += i
    }
    return chosen.map { start[it] to end[it] }
}

private fun DrawScope.arrow(from: Offset, to: Offset, width: Float) {
    val along = (to - from) / (to - from).getDistance()
    val side = Offset(-along.y, along.x)
    drawLine(Emerald, from, to, width, StrokeCap.Round)
    drawLine(Emerald, to, to - along * (4 * width) + side * (2.5f * width), width, StrokeCap.Round)
    drawLine(Emerald, to, to - along * (4 * width) - side * (2.5f * width), width, StrokeCap.Round)
}

@Composable
internal fun Figure(demo: Demo, phase: () -> Float, arrows: Boolean, modifier: Modifier) {
    Canvas(modifier) {
        val unit = size.height / 100
        val left = (size.width - size.height) / 2 // square grid, centred
        fun place(p: Offset) = Offset(left + p.x * unit, p.y * unit)
        val pose = demo.pose(phase()).map(::place)

        drawLine(Muted, Offset(0f, 94 * unit), Offset(size.width, 94 * unit), unit)
        if (demo.props.isNotEmpty()) {
            points(demo.props).chunked(2) { drawLine(Muted, place(it[0]), place(it[1]), 1.5f * unit, StrokeCap.Round) }
        }

        fun color(part: Part, far: Boolean): Color {
            val base = if (part in demo.parts) Amber else Ink
            return if (far) lerp(base, Tile, 0.55f) else base
        }
        // A dark casing keeps crossing limbs apart.
        fun limb(a: Offset, b: Offset, part: Part, far: Boolean) {
            val width = (if (part == Part.TORSO) 6f else if (part == Part.THIGHS) 4.8f else 4f) * unit
            drawLine(Tile, a, b, width + 2 * unit, StrokeCap.Round)
            drawLine(color(part, far), a, b, width, StrokeCap.Round)
        }
        fun chain(root: Int, middle: Int, tip: Int, upper: Part, lower: Part, far: Boolean) {
            limb(pose[root], pose[middle], upper, far)
            limb(pose[middle], pose[tip], lower, far)
            drawCircle(color(lower, far), 2.4f * unit, pose[middle])
            if (lower == Part.SHINS && demo.facing != 0) {
                // The toes stay on the floor while the heel lifts.
                val ankle = pose[tip]
                val toeY = if (ankle.y > 76 * unit) 92 * unit else ankle.y
                limb(ankle, Offset(ankle.x + demo.facing * 7 * unit, toeY), lower, far)
            }
        }
        val far = !demo.front
        chain(2, 9, 10, Part.THIGHS, Part.SHINS, far)
        if (far) chain(1, 5, 6, Part.ARMS, Part.ARMS, true)
        limb(pose[1], pose[2], Part.TORSO, false)
        chain(2, 7, 8, Part.THIGHS, Part.SHINS, false)
        drawCircle(Tile, 6.5f * unit, pose[0])
        drawCircle(Ink, 5.5f * unit, pose[0])
        // Arms go over the head so overhead reaches stay visible.
        if (!far) chain(1, 5, 6, Part.ARMS, Part.ARMS, false)
        chain(1, 3, 4, Part.ARMS, Part.ARMS, false)

        if (arrows) {
            if (demo.orbit > 0f) {
                val base = points(demo.from)
                listOf(4, 6).forEach {
                    val centre = place(base[it])
                    val radius = (demo.orbit + 4) * unit
                    drawArc(
                        Emerald, -60f, 300f, false, centre - Offset(radius, radius), Size(2 * radius, 2 * radius),
                        style = Stroke(1.5f * unit, cap = StrokeCap.Round),
                    )
                    val end = centre + Offset(-0.5f * radius, -0.866f * radius)
                    arrow(end - Offset(3 * unit, -1.7f * unit), end, 1.5f * unit)
                }
            } else {
                demo.movers().forEach { (start, end) -> arrow(place(start), place(end), 1.5f * unit) }
            }
        }
    }
}
