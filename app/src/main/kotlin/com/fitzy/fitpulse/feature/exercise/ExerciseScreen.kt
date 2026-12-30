package com.fitzy.fitpulse.feature.exercise

import com.fitzy.fitpulse.domain.timerCue
import com.fitzy.fitpulse.core.database.WorkoutEntity
import com.fitzy.fitpulse.domain.Effort
import com.fitzy.fitpulse.domain.REST_SECONDS
import com.fitzy.fitpulse.domain.WORK_SECONDS
import com.fitzy.fitpulse.domain.routine
import com.fitzy.fitpulse.ui.Choices
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import com.fitzy.fitpulse.ui.LazyPage
import androidx.compose.ui.platform.LocalView
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import com.fitzy.fitpulse.domain.exerciseCategories
import com.fitzy.fitpulse.R
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.heading
import androidx.compose.foundation.layout.padding
import android.media.MediaPlayer
import com.fitzy.fitpulse.ui.theme.TileHigh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.Box
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.LinearEasing
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import com.fitzy.fitpulse.ui.theme.Emerald
import com.fitzy.fitpulse.ui.theme.Tile
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fitzy.fitpulse.core.database.ExerciseEntity
import com.fitzy.fitpulse.domain.Exercise
import com.fitzy.fitpulse.domain.roll
import com.fitzy.fitpulse.ui.Bento
import com.fitzy.fitpulse.ui.Page
import com.fitzy.fitpulse.ui.theme.Amber
import com.fitzy.fitpulse.ui.theme.Metric
import com.fitzy.fitpulse.ui.theme.Muted
import com.fitzy.fitpulse.domain.exerciseKcal
import com.fitzy.fitpulse.domain.topLightBurner
import kotlin.random.Random
import kotlinx.coroutines.delay

private const val SECONDS = 30

@Composable
fun ExerciseScreen(
    exercises: List<ExerciseEntity>,
    onFavorite: (String, Boolean) -> Unit,
    onBan: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    random: Random = Random.Default,
    workouts: List<WorkoutEntity> = emptyList(),
    onWorkout: (String, Int) -> Unit = { _, _ -> },
    wanted: String? = null,
    onOpened: () -> Unit = {},
    weightKg: Double? = null,
) {
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var favoritesOnly by rememberSaveable { mutableStateOf(false) }
    var moves by rememberSaveable { mutableStateOf<List<String>>(emptyList()) }
    var minutes by rememberSaveable { mutableIntStateOf(10) }
    // Held here so the list keeps its place while a detail or routine is open.
    val scroll = rememberLazyListState()
    LaunchedEffect(wanted) {
        if (wanted != null) {
            open = wanted
            moves = emptyList()
            onOpened()
        }
    }
    val pool = exercises.map { Exercise(it.name, it.isFavorite, it.isBanned) }
    val current = exercises.firstOrNull { it.name == open }
    BackHandler(current != null || moves.isNotEmpty()) { open = null; moves = emptyList() }

    if (moves.isNotEmpty()) {
        Page("Routine", modifier) {
            Routine(moves, { seconds -> onWorkout("Routine, ${moves.size} moves", seconds) }) { moves = emptyList() }
        }
        return
    }
    if (current != null) {
        Page(current.name, modifier) {
            Detail(current, weightKg, onFavorite, onBan, { onWorkout(current.name, SECONDS) }) { open = null }
        }
        return
    }
    // Favorites first, banned last.
    val shown = exercises
        .filter { !favoritesOnly || it.isFavorite }
        .sortedWith(
            compareBy(
                { exerciseCategories[it.name]?.effort }, { exerciseCategories[it.name]?.area },
                { it.isBanned }, { !it.isFavorite }, { it.name },
            ),
        )
    LazyPage("Move", modifier, scroll) {
        item(key = "controls") {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Bento {
                    Text("Routine", style = MaterialTheme.typography.titleLarge)
                    Choices(listOf(5, 10, 20), minutes, { "$it min" }) { minutes = it }
                    Text("${WORK_SECONDS} seconds each with ${REST_SECONDS} seconds rest, favorites first.", color = Muted)
                    Button(
                        { moves = routine(pool.filter { exerciseCategories[it.name]?.effort != Effort.HARD }, minutes, random) },
                        Modifier.fillMaxWidth(),
                    ) { Text("Start routine") }
                }
                Text("Pick a random exercise", style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Effort.entries.forEach { effort ->
                        val deck = pool.filter { exerciseCategories[it.name]?.effort == effort }
                        Button(
                            { open = roll(deck, random, favoritesOnly)?.name },
                            Modifier.weight(1f),
                            enabled = deck.any { !it.isBanned && (!favoritesOnly || it.isFavorite) },
                            contentPadding = PaddingValues(horizontal = 8.dp),
                        ) { Text(effort.name.lowercase().replaceFirstChar(Char::uppercase)) }
                    }
                }
                FilterChip(favoritesOnly, { favoritesOnly = !favoritesOnly }, { Text("Favorites deck only") })
                if (favoritesOnly && exercises.none { it.isFavorite }) Text("No favorites yet.", color = Muted)
                Text(
                    "Calories are estimates per $SECONDS seconds for " +
                        (if (weightKg == null) "a 70 kg adult" else "your latest weight") +
                        ".",
                    style = MaterialTheme.typography.bodySmall, color = Muted,
                )
                workouts.take(3).forEach {
                    val on = DateTimeFormatter.ofPattern("EEE HH:mm").format(Instant.ofEpochMilli(it.atMillis).atZone(ZoneId.systemDefault()))
                    Text("Done: ${it.name}, $on", style = MaterialTheme.typography.bodySmall, color = Muted)
                }
            }
        }
        items(shown, key = { it.name }) {
            val category = exerciseCategories[it.name]
            // A heading belongs to the first row of its group.
            val before = shown.getOrNull(shown.indexOf(it) - 1)?.let { previous -> exerciseCategories[previous.name] }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (category != null && category.effort != before?.effort) {
                    Text(
                        "${category.effort.name.lowercase().replaceFirstChar(Char::uppercase)} effort",
                        Modifier.semantics { heading() },
                        style = MaterialTheme.typography.titleLarge,
                    )
                }
                if (category != null && category != before) {
                    Text(category.area, style = MaterialTheme.typography.labelLarge, color = Muted)
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).clickable { open = it.name }
                        .alpha(if (it.isBanned) 0.5f else 1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    demos[it.name]?.let { demo ->
                        DemoThumbnail(demo, Modifier.size(72.dp).clip(RoundedCornerShape(16.dp)).background(Tile))
                    }
                    Column(Modifier.weight(1f)) {
                        Text(it.name, style = MaterialTheme.typography.titleMedium)
                        Text(demos[it.name]?.muscles.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = Muted)
                        kcalText(it.name, weightKg)?.let { kcal ->
                            val top = if (topLightBurner(it.name)) ". Top light burner" else ""
                            Text(kcal + top, style = MaterialTheme.typography.labelLarge, color = Amber)
                        }
                    }
                    val tag = if (it.isBanned) "Banned" else if (it.isFavorite) "Favorite" else null
                    if (tag != null) Text(tag, style = MaterialTheme.typography.labelLarge, color = if (it.isBanned) Muted else Emerald)
                }
            }
        }
    }
}

private fun kcalText(name: String, kg: Double?): String? =
    exerciseKcal(name, kg ?: 70.0, SECONDS)?.let { "About %.1f kcal".format(it) }

@Composable
private fun Detail(
    exercise: ExerciseEntity,
    weightKg: Double?,
    onFavorite: (String, Boolean) -> Unit,
    onBan: (String, Boolean) -> Unit,
    onDone: () -> Unit,
    onBack: () -> Unit,
) {
    val demo = demos[exercise.name]
    TextButton(onBack) { Text("Back to all exercises") }
    if (demo != null) {
        Bento {
            DemoFigure(exercise.name, demo)
            Text(demo.muscles, color = Amber)
        }
        Bento { demo.steps.forEachIndexed { i, step -> Text("${i + 1}. $step") } }
    }
    kcalText(exercise.name, weightKg)?.let {
        Text("$it in $SECONDS seconds", style = MaterialTheme.typography.titleMedium)
        Text(
            (if (weightKg == null) "For a 70 kg adult. Log your weight for your own figure. " else "For your latest weight. ") +
                "Estimate from the 2024 Compendium of Physical Activities.",
            style = MaterialTheme.typography.bodySmall, color = Muted,
        )
    }
    Timer(exercise.name, onDone)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton({ onFavorite(exercise.name, !exercise.isFavorite) }) {
            Text(if (exercise.isFavorite) "Remove favorite" else "Add favorite")
        }
        OutlinedButton({ onBan(exercise.name, !exercise.isBanned) }) {
            Text(if (exercise.isBanned) "Unban" else "Ban from rolls")
        }
    }
}

@Composable
private fun Timer(name: String, onDone: () -> Unit) {
    val context = LocalContext.current
    var running by rememberSaveable(name) { mutableStateOf(false) }
    var left by rememberSaveable(name) { mutableIntStateOf(SECONDS) }
    val speech = remember { TextToSpeech(context.applicationContext) { } }
    val chime = remember { MediaPlayer.create(context.applicationContext, R.raw.timer_done) }
    DisposableEffect(Unit) {
        onDispose {
            speech.shutdown()
            chime?.release()
        }
    }
    fun say(text: String) {
        speech.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }
    LaunchedEffect(running) {
        if (!running) return@LaunchedEffect
        say("Start $name")
        while (left > 0) {
            delay(1000)
            left--
            timerCue(left, SECONDS)?.let(::say)
        }
        onDone()
        chime?.start()
        delay(1200) // let the chime finish before speaking
        say("Done. Nice work.")
        running = false
    }
    Bento {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Ring empties as the set runs.
            val remaining by animateFloatAsState(left / SECONDS.toFloat(), tween(1000, easing = LinearEasing), label = "timer")
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(
                    { remaining }, Modifier.size(88.dp), color = Amber, strokeWidth = 8.dp, trackColor = TileHigh,
                )
                Text("${left}s", style = Metric.copy(fontSize = 24.sp))
            }
            Button({
                if (!running && left == 0) left = SECONDS
                running = !running
            }) { Text(if (running) "Pause" else "Start timer") }
            TextButton({ running = false; left = SECONDS }) { Text("Reset") }
        }
    }
}

/** Work and rest alternate until the last move. The screen stays on. */
@Composable
private fun Routine(moves: List<String>, onDone: (Int) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    var index by rememberSaveable { mutableIntStateOf(0) }
    var resting by rememberSaveable { mutableStateOf(false) }
    var left by rememberSaveable { mutableIntStateOf(WORK_SECONDS) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var done by rememberSaveable { mutableStateOf(false) }
    val speech = remember { TextToSpeech(context.applicationContext) { } }
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            speech.shutdown()
        }
    }
    fun say(text: String) {
        speech.speak(text, TextToSpeech.QUEUE_FLUSH, null, text)
    }
    LaunchedEffect(paused, done) {
        while (!paused && !done) {
            delay(1000)
            left--
            if (left > 0) {
                if (!resting) timerCue(left, WORK_SECONDS)?.let(::say)
            } else if (index == moves.lastIndex && !resting) {
                done = true
                onDone(moves.size * WORK_SECONDS)
                say("Routine done. Nice work.")
            } else if (!resting) {
                resting = true
                left = REST_SECONDS
                say("Rest. Next, ${moves[index + 1]}")
            } else {
                index++
                resting = false
                left = WORK_SECONDS
                say("Start ${moves[index]}")
            }
        }
    }
    if (done) {
        Text("Routine done", style = MaterialTheme.typography.headlineSmall)
        Button(onExit, Modifier.fillMaxWidth()) { Text("Back to Move") }
        return
    }
    val shown = if (resting) moves[index + 1] else moves[index]
    Text("Move ${index + 1} of ${moves.size}", color = Muted)
    Text(if (resting) "Rest. Next: $shown" else shown, style = MaterialTheme.typography.headlineSmall)
    demos[shown]?.let { Bento { DemoFigure(shown, it) } }
    Text("${left}s", style = Metric.copy(fontSize = 56.sp), color = if (resting) Muted else Amber)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button({ paused = !paused }) { Text(if (paused) "Resume" else "Pause") }
        OutlinedButton(onExit) { Text("Stop") }
    }
}
