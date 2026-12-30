package com.fitzy.fitpulse.core.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fitzy.fitpulse.FitPulseApp
import com.fitzy.fitpulse.MainActivity
import com.fitzy.fitpulse.R
import com.fitzy.fitpulse.domain.isQuiet
import com.fitzy.fitpulse.domain.Effort
import com.fitzy.fitpulse.domain.Exercise
import com.fitzy.fitpulse.domain.MOVE_MINUTES
import com.fitzy.fitpulse.domain.exerciseCategories
import com.fitzy.fitpulse.domain.roll
import com.fitzy.fitpulse.domain.shouldNudgeToMove
import com.fitzy.fitpulse.domain.shouldRemindWater
import com.fitzy.fitpulse.domain.waterGoalMl
import com.fitzy.fitpulse.domain.sunTarget
import com.fitzy.fitpulse.domain.unfinishedGoals
import com.fitzy.fitpulse.feature.today.PRODUCE
import com.fitzy.fitpulse.feature.today.SUN as SUN_HABIT
import java.time.LocalDate
import java.time.LocalDateTime
import com.fitzy.fitpulse.widget.refreshWidget
import java.time.Duration
import java.time.Instant
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlinx.coroutines.flow.first

private const val SEDENTARY = "sedentary"
private const val MOVE = "move"
private const val WATER = "water"
private const val EVENING = "evening"
private const val SUN = "sun"
private val QUIET_START = LocalTime.of(22, 0)
private val QUIET_END = LocalTime.of(7, 0)

fun setUpNotifications(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(SEDENTARY, "Movement reminders", NotificationManager.IMPORTANCE_DEFAULT).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 60, 80, 60) // double click
        },
    )
    manager.createNotificationChannel(
        NotificationChannel(WATER, "Water reminders", NotificationManager.IMPORTANCE_DEFAULT),
    )
    manager.createNotificationChannel(
        NotificationChannel(EVENING, "Evening goals reminder", NotificationManager.IMPORTANCE_DEFAULT),
    )
    manager.createNotificationChannel(
        NotificationChannel(SUN, "Sun timer", NotificationManager.IMPORTANCE_HIGH),
    )
    val work = WorkManager.getInstance(context)
    work.cancelUniqueWork(SEDENTARY) // the 0.1.x hourly check
    work.enqueueUniquePeriodicWork(
        WATER, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<WaterWorker>(2, TimeUnit.HOURS).build(),
    )
}

/** [replace] restarts the countdown, for when the user changes the setting. */
fun scheduleMoveReminder(context: Context, on: Boolean, minutes: Int, replace: Boolean) {
    val work = WorkManager.getInstance(context)
    if (!on) {
        work.cancelUniqueWork(MOVE)
        return
    }
    val every = minutes.coerceIn(MOVE_MINUTES).toLong()
    val policy = if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP
    val request = PeriodicWorkRequestBuilder<MoveWorker>(every, TimeUnit.MINUTES)
        .setInitialDelay(every, TimeUnit.MINUTES).build()
    work.enqueueUniquePeriodicWork(MOVE, policy, request)
}

/** Once a day at [hour]. [replace] moves it, for when the user changes the setting. */
fun scheduleEveningReminder(context: Context, on: Boolean, hour: Int, replace: Boolean) {
    val work = WorkManager.getInstance(context)
    if (!on) {
        work.cancelUniqueWork(EVENING)
        return
    }
    val now = LocalDateTime.now()
    var next = now.toLocalDate().atTime(hour, 0)
    if (next <= now) next = next.plusDays(1)
    val policy = if (replace) ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE else ExistingPeriodicWorkPolicy.KEEP
    val request = PeriodicWorkRequestBuilder<EveningWorker>(24, TimeUnit.HOURS)
        .setInitialDelay(Duration.between(now, next).toMillis(), TimeUnit.MILLISECONDS).build()
    work.enqueueUniquePeriodicWork(EVENING, policy, request)
}

/** Notifies when the running sun timer reaches today's target; null cancels. */
fun scheduleSunAlert(context: Context, inMinutes: Int?) {
    val work = WorkManager.getInstance(context)
    if (inMinutes == null) {
        work.cancelUniqueWork(SUN)
        return
    }
    val request = OneTimeWorkRequestBuilder<SunWorker>().setInitialDelay(inMinutes.toLong(), TimeUnit.MINUTES).build()
    work.enqueueUniqueWork(SUN, ExistingWorkPolicy.REPLACE, request)
}

@SuppressLint("MissingPermission")
private fun notify(context: Context, channel: String, id: Int, title: String, text: String, exercise: String? = null) {
    val allowed = android.os.Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!allowed) return
    val intent = Intent(context, MainActivity::class.java)
        .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra(MainActivity.EXTRA_EXERCISE, exercise)
    val open = PendingIntent.getActivity(context, id, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val note = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_pulse).setContentTitle(title).setContentText(text)
        .setContentIntent(open).setAutoCancel(true).build()
    NotificationManagerCompat.from(context).notify(id, note)
}

class MoveWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        refreshWidget(app)
        val settings = app.prefs.settings.first()
        if (!settings.sedentaryAlerts) return Result.success()
        val now = Instant.now()
        val steps = app.health.stepsSince(now.minus(Duration.ofMinutes(settings.moveMinutes.toLong())), now)
        if (shouldNudgeToMove(steps, isQuiet(LocalTime.now(), QUIET_START, QUIET_END))) {
            val deck = app.dao.exercises().first().map { Exercise(it.name, it.isFavorite, it.isBanned) }
            val pick = roll(deck.filter { exerciseCategories[it.name]?.effort != Effort.HARD }, Random.Default)?.name
            notify(app, SEDENTARY, 1, "Time to stand up", pick?.let { "Try 30 seconds of $it." } ?: "Stand up and stretch.", pick)
        }
        return Result.success()
    }
}

class WaterWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        if (!app.prefs.settings.first().waterReminders) return Result.success()
        val weight = app.dao.weights().first().lastOrNull()?.kg ?: return Result.success()
        val goal = waterGoalMl(weight, app.health.snapshot().exerciseMinutes ?: 0)
        val drunk = app.dao.waterSince(app.startOfToday()).first()
        val time = LocalTime.now()
        if (shouldRemindWater(drunk, goal, isQuiet(time, QUIET_START, QUIET_END), time.hour + time.minute / 60.0)) {
            notify(app, WATER, 2, "Drink some water", "${goal - drunk} mL left today.")
        }
        return Result.success()
    }
}

class SunWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        if (app.prefs.settings.first().sunStartedAt != null) {
            notify(app, SUN, 3, "Sun target reached", "Cover up or head inside, then stop the timer.")
        }
        return Result.success()
    }
}

class EveningWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        val s = app.prefs.settings.first()
        // Android can deliver late; never wake someone for it.
        if (!s.eveningReminder || isQuiet(LocalTime.now(), QUIET_START, QUIET_END)) return Result.success()
        val today = LocalDate.now().toEpochDay()
        val habits = app.dao.habits().first().filter { it.epochDay == today }.associate { it.habit to it.amount }
        val health = app.health.snapshot()
        val weight = app.dao.weights().first().lastOrNull()?.kg
        val workoutMinutes = app.dao.workouts().first().filter { it.atMillis >= app.startOfToday() }.sumOf { it.seconds } / 60
        val left = unfinishedGoals(
            waterMl = app.dao.waterSince(app.startOfToday()).first(),
            waterGoalMl = weight?.let { waterGoalMl(it, health.exerciseMinutes ?: 0) },
            sunMinutes = habits[SUN_HABIT] ?: 0,
            // No daylight nudge after dark, and none without today's UV.
            sunTarget = s.uvMax?.takeIf { s.uvDay == today && s.eveningHour < 19 }?.let { sunTarget(s.skin, it, s.covered).minutes },
            portions = habits[PRODUCE] ?: 0,
            // Health Connect may be unreadable in the background; unknown is not zero.
            activeMinutes = if (health.available && health.exerciseMinutes == null) null else maxOf(health.exerciseMinutes ?: 0, workoutMinutes),
        )
        if (left.isNotEmpty()) notify(app, EVENING, 4, "Still to do today", left.joinToString(", "))
        return Result.success()
    }
}
