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
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.fitzy.fitpulse.FitPulseApp
import com.fitzy.fitpulse.MainActivity
import com.fitzy.fitpulse.R
import com.fitzy.fitpulse.domain.isQuiet
import com.fitzy.fitpulse.domain.shouldAlertSedentary
import com.fitzy.fitpulse.domain.shouldRemindWater
import com.fitzy.fitpulse.domain.waterGoalMl
import com.fitzy.fitpulse.widget.refreshWidget
import java.time.Instant
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private const val SEDENTARY = "sedentary"
private const val WATER = "water"
private val QUIET_START = LocalTime.of(22, 0)
private val QUIET_END = LocalTime.of(7, 0)

fun setUpNotifications(context: Context) {
    val manager = context.getSystemService(NotificationManager::class.java)
    manager.createNotificationChannel(
        NotificationChannel(SEDENTARY, "Movement nudges", NotificationManager.IMPORTANCE_DEFAULT).apply {
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 60, 80, 60) // double click
        },
    )
    manager.createNotificationChannel(
        NotificationChannel(WATER, "Water reminders", NotificationManager.IMPORTANCE_DEFAULT),
    )
    val work = WorkManager.getInstance(context)
    work.enqueueUniquePeriodicWork(
        SEDENTARY, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<SedentaryWorker>(1, TimeUnit.HOURS).build(),
    )
    work.enqueueUniquePeriodicWork(
        WATER, ExistingPeriodicWorkPolicy.KEEP, PeriodicWorkRequestBuilder<WaterWorker>(2, TimeUnit.HOURS).build(),
    )
}

@SuppressLint("MissingPermission")
private fun notify(context: Context, channel: String, id: Int, title: String, text: String) {
    val allowed = android.os.Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    if (!allowed) return
    val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    val note = NotificationCompat.Builder(context, channel)
        .setSmallIcon(R.drawable.ic_pulse).setContentTitle(title).setContentText(text)
        .setContentIntent(open).setAutoCancel(true).build()
    NotificationManagerCompat.from(context).notify(id, note)
}

class SedentaryWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        refreshWidget(app)
        val on = app.prefs.settings.first().sedentaryAlerts
        if (!on || isQuiet(LocalTime.now(), QUIET_START, QUIET_END)) return Result.success()
        val health = app.health.snapshot()
        if (shouldAlertSedentary(health.stepsLastHour, health.lastSync, Instant.now())) {
            notify(app, SEDENTARY, 1, "Time to move", "Under 50 steps in the last hour.")
        }
        return Result.success()
    }
}

class WaterWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val app = applicationContext as FitPulseApp
        if (!app.prefs.settings.first().waterReminders) return Result.success()
        val weight = app.dao.weights().first().lastOrNull()?.kg ?: return Result.success()
        val goal = waterGoalMl(weight, app.health.snapshot().exerciseMinutes)
        val drunk = app.dao.waterSince(app.startOfToday()).first()
        if (shouldRemindWater(drunk, goal, isQuiet(LocalTime.now(), QUIET_START, QUIET_END))) {
            notify(app, WATER, 2, "Drink some water", "${goal - drunk} mL left today.")
        }
        return Result.success()
    }
}
