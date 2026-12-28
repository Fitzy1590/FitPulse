package com.fitzy.fitpulse.domain

import java.time.LocalTime

/** Quiet window may cross midnight, for example 22:00 to 07:00. */
fun isQuiet(now: LocalTime, start: LocalTime, end: LocalTime): Boolean =
    if (start <= end) now >= start && now < end else now >= start || now < end

