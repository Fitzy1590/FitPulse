package com.fitzy.fitpulse.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class InsightsTest {
    @Test fun streakSurvivesAnOpenToday() {
        assertEquals(2, streak(setOf(8L, 9L), today = 10))
        assertEquals(3, streak(setOf(8L, 9L, 10L), today = 10))
        assertEquals(0, streak(setOf(8L), today = 10))
    }

    @Test fun weekComparesWithTheOneBefore() {
        assertNull(week(mapOf(1L to 500L), today = 20))
        assertEquals(Week(300, 100), week(mapOf(20L to 300L, 13L to 200L), today = 20))
        assertEquals(Week(300, null), week(mapOf(20L to 300L), today = 20))
    }

    @Test fun secretsNeverReachTheLog() {
        val secret = "AIzaSyA1234567890abcdef"
        listOf(secret, "x-goog-api-key: $secret", "?key=abc123&x=1", "Authorization: Bearer abc.def", "password=hunter2").forEach {
            val out = redact(it)
            assertFalse(secret in out || "abc123" in out || "abc.def" in out || "hunter2" in out, out)
        }
        assertEquals("plain text stays", redact("plain text stays"))
    }

    @Test fun aBackupCannotPlantValuesThatCrashTheApp() {
        val bad = """{"profile":{"heightCm":-1,"ageYears":0},"weights":[{"epochDay":1,"kg":0},{"epochDay":2,"kg":80}],"meals":[]}"""
        val backup = decodeBackup(bad)!!
        assertNull(backup.profile.heightCm)
        assertNull(backup.profile.ageYears)
        assertEquals(listOf(80.0), backup.weights.map { it.kg })
    }
}
