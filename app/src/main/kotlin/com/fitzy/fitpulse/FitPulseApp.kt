package com.fitzy.fitpulse

import android.app.Application
import com.fitzy.fitpulse.core.database.FitDatabase
import com.fitzy.fitpulse.core.database.seedEntities
import com.fitzy.fitpulse.core.healthconnect.HealthConnectSource
import com.fitzy.fitpulse.core.notifications.setUpNotifications
import com.fitzy.fitpulse.core.prefs.Prefs
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Manual dependency container. */
open class FitPulseApp : Application() {
    val dao by lazy { FitDatabase.open(this).dao() }
    val prefs by lazy { Prefs(this) }
    val health by lazy { HealthConnectSource(this) }
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        scope.launch { dao.seed(seedEntities()) }
        setUpNotifications(this)
    }

    fun startOfToday(): Long = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
}
