package io.github.bonfiglioalessio.openlauncher.trellis.weather

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeMoodTest {
    @Test fun rain() {
        val m = HomeMood.mood(12, 63, "#FFB300")
        assertEquals("#38BDF8", m.accentHex)
        assertTrue(m.dimBoost > 0f)
    }
    @Test fun greetings() {
        assertEquals("Good morning.", HomeMood.mood(9, null, "#FFB300").greeting)
        assertEquals("Good evening.", HomeMood.mood(21, null, "#FFB300").greeting)
        assertEquals("Still up?", HomeMood.mood(2, null, "#FFB300").greeting)
    }
    @Test fun dayKeepsProfileAccent() {
        assertEquals("#FFB300", HomeMood.mood(12, 0, "#FFB300").accentHex)
    }
}
