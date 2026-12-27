package com.fitzy.fitpulse.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteTest {
    @Test fun geminiTextReadsModelOutput() {
        assertEquals("{}", geminiText("""{"steps":[{"type":"thought"},{"type":"model_output","content":[{"type":"text","text":"{}"}]}]}"""))
        assertNull(geminiText("""{"error":{"code":400}}"""))
        assertNull(geminiText("not json"))
    }

    @Test fun requestCarriesImage() {
        val body = geminiRequestBody("m", "QUJD")
        assertTrue("\"data\":\"QUJD\"" in body)
        assertTrue("\"store\":false" in body)
    }

    @Test fun productNeedsCalories() {
        val ok = parseProduct("""{"product":{"product_name":"Oats","nutriments":{"energy-kcal_100g":389,"proteins_100g":"16.9"}}}""")
        assertEquals(389, ok?.calories)
        assertEquals(16.9, ok?.proteinG)
        assertNull(parseProduct("""{"product":{"product_name":"Oats","nutriments":{}}}"""))
        assertNull(parseProduct("""{"status":0}"""))
    }

    @Test fun progressIsClamped() {
        assertEquals(0.5, weightProgress(90.0, 85.0, 80.0))
        assertEquals(0.0, weightProgress(90.0, 95.0, 80.0))
        assertEquals(1.0, weightProgress(60.0, 72.0, 70.0))
    }

    @Test fun timerCuesSkipWhatDoesNotFit() {
        assertEquals(listOf("20 seconds left", "10 seconds left", "5 seconds left", "3", "2", "1"), (29 downTo 0).mapNotNull { timerCue(it, 30) })
        assertEquals(listOf("10 seconds left", "5 seconds left", "3", "2", "1"), (20 downTo 0).mapNotNull { timerCue(it, 20) })
    }

    @Test fun everyExerciseHasACategory() {
        assertEquals(seedExercises.map { it.name }.toSet(), exerciseCategories.keys)
    }
}
