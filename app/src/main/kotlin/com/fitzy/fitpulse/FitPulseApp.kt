package com.fitzy.fitpulse

import android.app.Application
import com.fitzy.fitpulse.core.database.FitDatabase
import com.fitzy.fitpulse.core.database.seedEntities
import com.fitzy.fitpulse.core.diag.Diag
import com.fitzy.fitpulse.core.healthconnect.HealthConnectSource
import com.fitzy.fitpulse.core.notifications.scheduleEveningReminder
import com.fitzy.fitpulse.core.notifications.scheduleMoveReminder
import com.fitzy.fitpulse.core.notifications.setUpNotifications
import com.fitzy.fitpulse.core.prefs.Prefs
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Manual dependency container. */
open class FitPulseApp : Application() {
    val db by lazy { FitDatabase.open(this) }
    val dao by lazy { db.dao() }
    val prefs by lazy { Prefs(this) }
    val health by lazy { HealthConnectSource(this) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        Diag.install(this)
        scope.launch { dao.seed(seedEntities()) }
        setUpNotifications(this)
        scope.launch {
            val s = prefs.settings.first()
            scheduleMoveReminder(this@FitPulseApp, s.sedentaryAlerts, s.moveMinutes, replace = false)
            scheduleEveningReminder(this@FitPulseApp, s.eveningReminder, s.eveningHour, replace = false)
        }
    }

    fun startOfToday(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
