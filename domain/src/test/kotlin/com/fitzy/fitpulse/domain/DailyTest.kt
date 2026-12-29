package com.fitzy.fitpulse.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class DailyTest {
    @Test fun sunTargets() {
        assertEquals(8, sunTarget(Skin.LIGHTER, 6.0, covered = false).minutes)
        assertEquals(15, sunTarget(Skin.LIGHTER, 3.0, covered = true).minutes)
        assertEquals(20, sunTarget(Skin.DARKER, 6.0, covered = false).minutes)
        assertEquals(30, sunTarget(Skin.LIGHTER, 2.0, covered = false).minutes)
        assertEquals(60, sunTarget(Skin.DARKER, 1.0, covered = false).minutes)
        assertEquals(15, sunTarget(Skin.HIGH_RISK, 9.0, covered = false).minutes)
    }

    @Test fun sunSession() {
        assertEquals(0, sunSessionMinutes(0, 20_000))
        assertEquals(12, sunSessionMinutes(0, 12 * 60_000L))
        assertEquals(MAX_SUN_SESSION, sunSessionMinutes(0, 86_400_000))
        assertEquals(0, sunSessionMinutes(60_000, 0))
    }

    @Test fun listsOnlyKnownUnfinishedGoals() {
        assertEquals(listOf("500 mL water", "7 min daylight", "2 fruit or veg", "2 active min"), unfinishedGoals(1500, 2000, 8, 15, 3, 20))
        assertEquals(emptyList(), unfinishedGoals(0, null, 0, null, 5, null))
    }

    @Test fun readsOpenMeteo() {
        assertEquals(5.5, parseUvMax("""{"daily":{"time":["x"],"uv_index_max":[5.5]}}"""))
        assertNull(parseUvMax("""{"daily":{"uv_index_max":[null]}}"""))
        assertEquals(Place("Perth, Australia", -31.9, 115.8), parsePlace("""{"results":[{"name":"Perth","country":"Australia","latitude":-31.9,"longitude":115.8}]}"""))
        assertNull(parsePlace("{}"))
    }
}
