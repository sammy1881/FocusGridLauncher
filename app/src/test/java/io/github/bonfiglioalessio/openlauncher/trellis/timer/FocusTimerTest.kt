package io.github.bonfiglioalessio.openlauncher.trellis.timer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusTimerTest {
    @Test fun format() {
        assertEquals("25:00", FocusTimer.formatRemaining(1500))
        assertEquals("00:59", FocusTimer.formatRemaining(59))
        assertEquals("00:00", FocusTimer.formatRemaining(0))
        assertEquals("00:00", FocusTimer.formatRemaining(-5))
        assertEquals("01:05", FocusTimer.formatRemaining(65))
    }
    @Test fun clampAndTotal() {
        assertEquals(1, FocusTimer.clampMinutes(0))
        assertEquals(240, FocusTimer.clampMinutes(999))
        assertEquals(1500, FocusTimer.totalSeconds(25))
    }
    @Test fun expired() {
        assertTrue(FocusTimer.isExpired(0))
        assertTrue(FocusTimer.isExpired(-1))
        assertFalse(FocusTimer.isExpired(1))
    }
}
