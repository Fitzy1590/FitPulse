package com.fitzy.fitpulse.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class ExerciseKcalTest {
    @Test fun everyMoveHasAnEstimate() = seedExercises.forEach { assertNotNull(exerciseKcal(it.name, 70.0), it.name) }

    @Test fun usesMetFormula() = assertEquals(5.25, exerciseKcal("Burpees", 80.0)!!, 0.001)

    @Test fun flamesOnlyTheTopLightMoves() {
        assertTrue(topLightBurner("Glute Bridges"))
        assertFalse(topLightBurner("Neck Turns"))
        assertFalse(topLightBurner("Burpees"))
    }
}
