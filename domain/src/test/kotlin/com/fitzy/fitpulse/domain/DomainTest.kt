package com.fitzy.fitpulse.domain

import java.time.LocalTime
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DomainTest {
    @Test fun formulas() {
        assertEquals(1780.0, bmr(80.0, 180.0, 30, Sex.MALE))
        assertEquals(1614.0, bmr(80.0, 180.0, 30, Sex.FEMALE))
        assertEquals(24.69, bmi(80.0, 180.0), 0.01)
        assertEquals(3100, waterGoalMl(80.0, 30))
        assertEquals(-580.0, netCalories(1500.0, 300.0, 1780.0))
        assertNull(netCalories(1500.0, null, 1780.0))
    }

    @Test fun bmiBoundaries() {
        assertEquals(BmiBand.UNDERWEIGHT, bmiBand(18.49))
        assertEquals(BmiBand.NORMAL, bmiBand(18.5))
        assertEquals(BmiBand.NORMAL, bmiBand(24.95))
        assertEquals(BmiBand.OVERWEIGHT, bmiBand(25.0))
        assertEquals(BmiBand.OBESE, bmiBand(30.0))
    }

    @Test fun rollsNeverReturnBanned() {
        val deck = seedExercises.mapIndexed { i, e -> e.copy(isBanned = i % 2 == 0, isFavorite = i < 4) }
        val random = Random(1)
        repeat(1_000) { assertFalse(roll(deck, random)!!.isBanned) }
        repeat(100) { assertTrue(roll(deck, random, favoritesOnly = true)!!.isFavorite) }
        assertNull(roll(deck.map { it.copy(isBanned = true) }, random))
        assertEquals(seedExercises.size, seedExercises.map { it.name }.toSet().size)
        assertTrue(exerciseCategories.values.count { it.effort == Effort.LIGHT } >= 50)
    }

    @Test fun mealParsingAndScaling() {
        val raw = """{"meal_name":"Salad","estimated_calories":420,"carbs_g":18.5,"protein_g":42.0,
            "fat_g":14.2,"volume_cm3":350,"confidence_score":0.94}"""
        val meal = parseMeal("```json\n$raw\n```")!!
        assertEquals(840, meal.scaled(5.0).calories)
        assertEquals(21.0, meal.scaled(0.5).proteinG)
        assertNull(parseMeal("not json"))
        assertNull(parseMeal(raw.replace("420", "-1")))
        assertNull(parseMeal(raw.replace("0.94", "4")))
    }

    @Test fun reminders() {
        val start = LocalTime.of(22, 0)
        val end = LocalTime.of(7, 0)
        assertTrue(isQuiet(LocalTime.of(23, 0), start, end))
        assertFalse(isQuiet(LocalTime.of(12, 0), start, end))
        assertTrue(shouldNudgeToMove(null, quiet = false))
        assertTrue(shouldNudgeToMove(10, quiet = false))
        assertFalse(shouldNudgeToMove(50, quiet = false))
        assertFalse(shouldNudgeToMove(null, quiet = true))
        assertFalse(shouldRemindWater(3000, 3000, quiet = false, hour = 21.9))
        assertTrue(shouldRemindWater(500, 3000, quiet = false, hour = 14.5))
        assertFalse(shouldRemindWater(1400, 3000, quiet = false, hour = 14.5))
        assertFalse(shouldRemindWater(0, 3000, quiet = false, hour = 7.0))
    }
}
