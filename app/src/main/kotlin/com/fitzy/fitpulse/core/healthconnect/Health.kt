package com.fitzy.fitpulse.core.healthconnect

import android.content.Context
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Null fields mean "no data", never zero. */
data class HealthSnapshot(
    val available: Boolean = false,
    val granted: Boolean = false,
    val steps: Long? = null,
    val activeKcal: Double? = null,
    val heartRate: Long? = null,
    val exerciseMinutes: Int = 0,
    val stepsLastHour: Long? = null,
    val lastSync: Instant? = null,
)

interface HealthSource {
    suspend fun snapshot(now: Instant = Instant.now()): HealthSnapshot
}

class HealthConnectSource(private val context: Context) : HealthSource {
    val available get() = HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
    private val client by lazy { HealthConnectClient.getOrCreate(context) }

    fun permissions(): Set<String> {
        if (!available) return emptySet()
        val background = client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND,
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        return READS + if (background) setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND) else emptySet()
    }

    override suspend fun snapshot(now: Instant): HealthSnapshot {
        if (!available) return HealthSnapshot()
        val granted = runCatching { client.permissionController.getGrantedPermissions() }.getOrDefault(emptySet())
        val dayStart = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val today = TimeRangeFilter.between(dayStart, now)
        val hour = TimeRangeFilter.between(now.minus(Duration.ofHours(1)), now)
        // Each read fails on its own: a denied type must not blank the others.
        val steps = runCatching {
            client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), today))[StepsRecord.COUNT_TOTAL]
        }.getOrNull()
        val lastHour = runCatching {
            client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), hour))[StepsRecord.COUNT_TOTAL]
        }.getOrNull()
        val kcal = runCatching {
            val metric = ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL
            client.aggregate(AggregateRequest(setOf(metric), today))[metric]?.inKilocalories
        }.getOrNull()
        val minutes = runCatching {
            val metric = ExerciseSessionRecord.EXERCISE_DURATION_TOTAL
            client.aggregate(AggregateRequest(setOf(metric), today))[metric]?.toMinutes()?.toInt()
        }.getOrNull()
        val heart = runCatching {
            client.readRecords(ReadRecordsRequest(HeartRateRecord::class, today, ascendingOrder = false, pageSize = 1))
                .records.firstOrNull()?.samples?.maxByOrNull { it.time }?.beatsPerMinute
        }.getOrNull()
        val lastSync = runCatching {
            client.readRecords(ReadRecordsRequest(StepsRecord::class, today, ascendingOrder = false, pageSize = 1))
                .records.firstOrNull()?.endTime
        }.getOrNull()
        return HealthSnapshot(
            available = true,
            granted = granted.containsAll(READS),
            steps = steps,
            activeKcal = kcal,
            heartRate = heart,
            exerciseMinutes = minutes ?: 0,
            // Fresh data with no steps in the hour is a real zero.
            stepsLastHour = lastHour ?: lastSync?.let { 0L },
            lastSync = lastSync,
        )
    }

    private companion object {
        val READS = setOf(
            HealthPermission.getReadPermission(StepsRecord::class),
            HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
            HealthPermission.getReadPermission(HeartRateRecord::class),
            HealthPermission.getReadPermission(ExerciseSessionRecord::class),
        )
    }
}
