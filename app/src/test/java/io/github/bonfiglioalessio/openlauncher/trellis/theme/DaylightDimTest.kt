package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DaylightDimTest {
    @Test fun nightIsDarker() {
        assertTrue(DaylightDim.alphaForHour(23, 0.25f) > DaylightDim.alphaForHour(12, 0.25f))
        assertEquals(0.45f, DaylightDim.alphaForHour(2, 0.25f), 0.001f)
    }
    @Test fun dayKeepsBase() {
        assertEquals(0.25f, DaylightDim.alphaForHour(12, 0.25f), 0.001f)
        assertEquals(0.25f, DaylightDim.alphaForHour(7, 0.25f), 0.001f)
    }
    @Test fun capped() {
        assertEquals(0.85f, DaylightDim.alphaForHour(23, 0.8f), 0.001f)
        assertEquals(0.85f, DaylightDim.alphaForHour(12, 0.9f), 0.001f)
    }
}
