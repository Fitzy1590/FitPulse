package com.fitzy.fitpulse.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RemoteTest {
    @Test fun geminiTextReadsFirstCandidate() {
        assertEquals("{}", geminiText("""{"candidates":[{"content":{"parts":[{"text":"{}"}]}}]}"""))
        assertNull(geminiText("""{"error":{"code":400}}"""))
        assertNull(geminiText("not json"))
    }

    @Test fun requestCarriesImage() {
        assertTrue("\"data\":\"QUJD\"" in geminiRequestBody("QUJD"))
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
}
