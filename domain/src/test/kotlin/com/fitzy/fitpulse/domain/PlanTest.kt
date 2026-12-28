package com.fitzy.fitpulse.domain

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PlanTest {
    @Test fun budget() {
        assertEquals(1794, targets(1795.0, 84.7, 140.0, Pace.LOSE).kcal)
        assertEquals(MIN_BUDGET, targets(900.0, 45.0, null, Pace.LOSE).kcal)
        val own = targets(1795.0, 84.7, null, Pace.KEEP, overrideKcal = 2000)
        assertEquals(2000, own.kcal)
        assertTrue(own.proteinG * 4 + own.carbsG * 4 + own.fatG * 9 in 1990..2010)
    }

    @Test fun routines() {
        val deck = listOf(Exercise("a", isFavorite = true), Exercise("b"), Exercise("c", isBanned = true))
        val moves = routine(deck, 5, Random(1))
        assertEquals(6, moves.size)
        assertEquals("a", moves.first())
        assertFalse("c" in moves)
        assertTrue(routine(emptyList(), 5, Random(1)).isEmpty())
    }

    @Test fun backupRoundTrip() {
        val backup = Backup(meals = listOf(Backup.Meal("Oats", 300, 50.0, 10.0, 6.0, 1L, 80.0)))
        assertEquals(backup, decodeBackup(backup.encode()))
        assertNull(decodeBackup("{}"))
        assertNull(decodeBackup("not json"))
    }
}
