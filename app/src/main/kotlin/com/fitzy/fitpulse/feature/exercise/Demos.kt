package com.fitzy.fitpulse.feature.exercise

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
)

private fun points(pose: String) = pose.trim().split(Regex("\\s+")).map(String::toFloat).chunked(2) { Offset(it[0], it[1]) }

/** Bones as point index pairs. */
private val bones = listOf(
    Triple(1, 2, Part.TORSO),
    Triple(1, 3, Part.ARMS), Triple(3, 4, Part.ARMS), Triple(1, 5, Part.ARMS), Triple(5, 6, Part.ARMS),
    Triple(2, 7, Part.THIGHS), Triple(7, 8, Part.SHINS), Triple(2, 9, Part.THIGHS), Triple(9, 10, Part.SHINS),
)

private const val STAND = "50 16 50 27 50 55 41 40 39 53 59 40 61 53 45 73 43 92 55 73 57 92"

val demos: Map<String, Demo> = mapOf(
    "Wall Sits" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Lean your back flat against a wall.", "Slide down until your thighs are level.", "Keep knees above ankles and breathe."),
        "33 32 33 42 33 68 38 54 46 66 38 54 46 66 55 70 55 92 58 70 58 92",
        "33 33 33 43 33 69 38 55 46 67 38 55 46 67 55 70 55 92 58 70 58 92",
        "28 10 28 92",
    ),
    "Jumping Jacks" to Demo(
        "Calves, shoulders, heart", setOf(Part.SHINS, Part.ARMS),
        listOf("Stand tall, arms by your sides.", "Jump your feet apart and raise your arms overhead.", "Jump back and land softly."),
        STAND, "50 14 50 25 50 53 37 16 45 5 63 16 55 5 39 70 29 90 61 70 71 90",
    ),
    "Desk Stretches" to Demo(
        "Upper back, neck", setOf(Part.TORSO, Part.ARMS),
        listOf("Sit upright on a chair.", "Reach both arms overhead.", "Lean gently to one side, then the other."),
        "44 24 43 35 41 62 36 21 40 9 52 21 49 9 62 64 62 92 64 64 66 92",
        "56 25 51 35 41 62 52 20 64 12 64 26 72 19 62 64 62 92 64 64 66 92",
        "30 64 48 64 32 64 32 92 30 36 32 64",
    ),
    "Bodyweight Squats" to Demo(
        "Quads, glutes, core", setOf(Part.THIGHS, Part.TORSO),
        listOf("Stand with feet shoulder-width apart.", "Push your hips back and bend your knees.", "Keep your chest up and drive through your heels."),
        "50 16 50 27 50 55 60 36 70 40 60 36 70 40 50 73 50 92 53 73 53 92",
        "52 34 48 44 34 68 60 50 72 48 60 50 72 48 57 70 50 92 60 70 53 92",
    ),
    "High Knees" to Demo(
        "Hip flexors, core, calves", setOf(Part.THIGHS, Part.TORSO),
        listOf("Stand tall.", "Drive one knee up to hip height, then the other.", "Pump your arms and stay on the balls of your feet."),
        "50 16 50 27 50 55 58 40 66 32 42 40 38 52 68 55 66 73 48 73 46 92",
        "50 16 50 27 50 55 42 40 38 52 58 40 66 32 48 73 46 92 68 55 66 73",
    ),
    "Chair Dips" to Demo(
        "Triceps, shoulders", setOf(Part.ARMS),
        listOf("Use a sturdy chair that cannot slide.", "Grip the front edge and move your hips off it.", "Bend your elbows to about a right angle, then press up."),
        "40 28 41 38 42 62 33 50 32 62 33 50 32 62 64 68 80 90 66 70 82 90",
        "40 40 41 50 43 76 24 56 32 62 24 56 32 62 66 74 80 90 68 76 82 90",
        "12 62 34 62 14 62 14 92 32 62 32 92 14 34 14 62",
    ),
    "Plank Holds" to Demo(
        "Core, shoulders", setOf(Part.TORSO),
        listOf("Rest on your forearms, elbows under shoulders.", "Keep a straight line from head to heels.", "Squeeze your glutes and keep breathing."),
        "18 64 28 68 56 74 28 86 16 86 30 86 18 86 72 79 88 86 74 80 90 86",
        "18 63 28 67 56 73 28 86 16 86 30 86 18 86 72 78 88 86 74 79 90 86",
    ),
    "Glute Bridges" to Demo(
        "Glutes, hamstrings", setOf(Part.THIGHS, Part.TORSO),
        listOf("Lie on your back, knees bent, feet flat.", "Lift your hips until shoulders and knees line up.", "Lower slowly."),
        "14 82 24 84 50 86 34 88 46 88 34 88 46 88 66 66 72 88 68 67 75 88",
        "14 82 24 84 49 66 34 88 46 88 34 88 46 88 68 62 72 88 70 63 75 88",
    ),
    "Mountain Climbers" to Demo(
        "Core, hip flexors, shoulders", setOf(Part.TORSO, Part.THIGHS),
        listOf("Start in a high plank.", "Drive one knee toward your chest.", "Switch legs quickly with your hips low."),
        "20 46 29 52 56 64 29 70 29 88 31 70 31 88 46 78 56 84 72 74 88 86",
        "20 46 29 52 56 64 29 70 29 88 31 70 31 88 72 74 88 86 46 78 56 84",
    ),
    "Arm Circles" to Demo(
        "Shoulders, upper back", setOf(Part.ARMS),
        listOf("Stand with arms straight out to the sides.", "Draw small circles, then bigger ones.", "Reverse direction halfway."),
        "50 16 50 27 50 55 36 24 22 20 64 24 78 20 45 73 43 92 55 73 57 92",
        "50 16 50 27 50 55 36 32 22 38 64 32 78 38 45 73 43 92 55 73 57 92",
    ),
    "Standing Calf Raises" to Demo(
        "Calves", setOf(Part.SHINS),
        listOf("Stand tall, holding a wall if needed.", "Rise onto the balls of your feet.", "Pause, then lower slowly."),
        STAND, "50 9 50 20 50 48 41 33 39 46 59 33 61 46 45 66 43 85 55 66 57 85",
    ),
    "Lunges" to Demo(
        "Quads, glutes", setOf(Part.THIGHS),
        listOf("Step one foot forward.", "Lower until both knees are near right angles.", "Push back up and swap sides."),
        "50 16 50 27 50 55 44 40 46 53 56 40 54 53 60 73 68 92 40 73 30 90",
        "50 32 50 43 50 70 44 56 46 68 56 56 54 68 70 70 70 92 44 88 26 90",
    ),
    "Side Planks" to Demo(
        "Obliques, core", setOf(Part.TORSO),
        listOf("Lie on your side, elbow under your shoulder.", "Lift your hips into a straight line.", "Hold, then change sides."),
        "22 56 30 63 54 82 28 86 40 86 34 48 38 34 72 85 88 88 73 87 90 90",
        "22 52 30 60 55 72 28 86 40 86 32 42 32 26 72 79 88 86 73 81 90 88",
    ),
    "Bicycle Crunches" to Demo(
        "Core, obliques", setOf(Part.TORSO, Part.THIGHS),
        listOf("Lie back with hands behind your head.", "Bring one elbow toward the opposite knee.", "Extend the other leg and switch with control."),
        "24 64 32 70 52 84 40 60 26 58 34 58 24 58 52 62 68 68 72 76 90 72",
        "24 64 32 70 52 84 34 58 24 58 40 60 26 58 72 76 90 72 52 62 68 68",
    ),
    "Doorway Chest Stretch" to Demo(
        "Chest, shoulders", setOf(Part.ARMS, Part.TORSO),
        listOf("Stand in a doorway, forearms on the frame.", "Step one foot forward.", "Lean through until your chest stretches. Do not force it."),
        "44 18 44 29 45 56 32 34 30 20 34 36 32 22 52 73 56 92 40 74 36 92",
        "54 20 52 31 49 57 34 32 30 20 36 34 32 22 62 73 62 92 42 75 36 92",
        "28 8 28 92",
    ),
)

@Composable
fun DemoFigure(name: String, demo: Demo, modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "rep").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Reverse), label = "t",
    )
    Figure(demo, { t }, modifier.fillMaxWidth().aspectRatio(1.4f).semantics { contentDescription = "Animated demo of $name" })
}

/** Still pose for list rows; the row text names the exercise. */
@Composable
fun DemoThumbnail(demo: Demo, modifier: Modifier = Modifier) = Figure(demo, { 1f }, modifier)

@Composable
private fun Figure(demo: Demo, progress: () -> Float, modifier: Modifier) {
    Canvas(modifier) {
        val t = progress()
        val unit = size.height / 100
        val left = (size.width - size.height) / 2 // square grid, centred
        fun place(p: Offset) = Offset(left + p.x * unit, p.y * unit)
        val pose = points(demo.from).zip(points(demo.to)) { a, b -> place(Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)) }
        drawLine(Muted, Offset(0f, 94 * unit), Offset(size.width, 94 * unit), unit)
        if (demo.props.isNotEmpty()) {
            points(demo.props).chunked(2) { drawLine(Muted, place(it[0]), place(it[1]), 2 * unit, StrokeCap.Round) }
        }
        bones.forEach { (a, b, part) ->
            drawLine(if (part in demo.parts) Amber else Ink, pose[a], pose[b], 4 * unit, StrokeCap.Round)
        }
        drawCircle(Ink, 6 * unit, pose[0])
    }
}
