package com.fitzy.fitpulse.domain

import java.time.Duration
import java.time.Instant
import java.time.LocalTime

/** Quiet window may cross midnight, for example 22:00 to 07:00. */
fun isQuiet(now: LocalTime, start: LocalTime, end: LocalTime): Boolean =
    if (start <= end) now >= start && now < end else now >= start || now < end

/**
 * [stepsLastHour] is null when there is no data. [lastSync] older than [maxAge] is stale:
 * the band may not have synced yet, so no alert.
 */
fun shouldAlertSedentary(
    stepsLastHour: Long?,
    lastSync: Instant?,
    now: Instant,
    maxAge: Duration = Duration.ofMinutes(30),
): Boolean {
    if (stepsLastHour == null || lastSync == null) return false
    return Duration.between(lastSync, now) <= maxAge && stepsLastHour < 50
}

fun shouldRemindWater(drunkMl: Int, goalMl: Int, quiet: Boolean): Boolean = !quiet && drunkMl < goalMl
