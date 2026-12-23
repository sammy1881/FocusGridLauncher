package io.github.bonfiglioalessio.openlauncher.trellis.schedule

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class ScheduleLogicTest {

    @Test fun `parseTime accepts HH colon mm and rejects junk`() {
        assertEquals(LocalTime.of(22, 0), ScheduleLogic.parseTime("22:00"))
        assertNull(ScheduleLogic.parseTime("25:00"))
        assertNull(ScheduleLogic.parseTime("9pm"))
        assertNull(ScheduleLogic.parseTime(null))
    }

    @Test fun `isWithin handles normal and overnight windows`() {
        assertTrue(ScheduleLogic.isWithin(LocalTime.of(22, 0), LocalTime.of(6, 0), LocalTime.of(23, 30)))
        assertTrue(ScheduleLogic.isWithin(LocalTime.of(22, 0), LocalTime.of(6, 0), LocalTime.of(5, 0)))
        assertFalse(ScheduleLogic.isWithin(LocalTime.of(22, 0), LocalTime.of(6, 0), LocalTime.of(12, 0)))
        assertTrue(ScheduleLogic.isWithin(LocalTime.of(9, 0), LocalTime.of(17, 0), LocalTime.of(12, 0)))
        assertFalse(ScheduleLogic.isWithin(LocalTime.of(9, 0), LocalTime.of(17, 0), LocalTime.of(17, 0)))
    }

    @Test fun `isDue fires once per day at or after the time`() {
        assertTrue(ScheduleLogic.isDue(LocalTime.of(21, 0), LocalTime.of(21, 5), null, "2026-12-23"))
        assertFalse(ScheduleLogic.isDue(LocalTime.of(21, 0), LocalTime.of(20, 59), null, "2026-12-23"))
        assertFalse(ScheduleLogic.isDue(LocalTime.of(21, 0), LocalTime.of(21, 5), "2026-12-23", "2026-12-23"))
    }
}
