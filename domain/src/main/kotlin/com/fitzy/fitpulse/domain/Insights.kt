package com.fitzy.fitpulse.domain

import kotlin.math.roundToInt

/** Consecutive days in [met], ending today, or yesterday while today is still open. */
fun streak(met: Set<Long>, today: Long): Int {
    var day = if (today in met) today else today - 1
    var count = 0
    while (day in met) {
        count++
        day--
    }
    return count
}

/** [average] is over days with data in the last seven; [change] is against the seven before, or null. */
data class Week(val average: Int, val change: Int?)

/** Null when the last seven days hold no data: unknown is not zero. */
fun week(perDay: Map<Long, Long>, today: Long): Week? {
    fun mean(days: LongRange) = days.mapNotNull { perDay[it] }.takeIf { it.isNotEmpty() }?.average()?.roundToInt()
    val now = mean(today - 6..today) ?: return null
    return Week(now, mean(today - 13..today - 7)?.let { now - it })
}

private val SECRETS = listOf(
    Regex("AIza[0-9A-Za-z_-]{10,}"),
    Regex("(?i)bearer\\s+[0-9A-Za-z._~+/=-]+"),
    Regex("(?i)((?:x-goog-api-key|api[_-]?key|key|token|password|passkey|secret|cookie|swid|espn_s2)[\"']?\\s*[=:]\\s*[\"']?)[^\\s\"'&,;]+"),
)

/** Applied before anything is written to the diagnostic log. */
fun redact(text: String): String = SECRETS.fold(text) { out, secret ->
    secret.replace(out) { (it.groupValues.getOrNull(1) ?: "") + "[REDACTED]" }
}
