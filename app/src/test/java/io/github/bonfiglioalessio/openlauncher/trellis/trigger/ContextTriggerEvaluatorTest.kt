package io.github.bonfiglioalessio.openlauncher.trellis.trigger

import io.github.bonfiglioalessio.openlauncher.trellis.model.ContextTrigger
import io.github.bonfiglioalessio.openlauncher.trellis.model.TriggerType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class ContextTriggerEvaluatorTest {
    private fun trigger(type: TriggerType, value: String, enabled: Boolean = true, id: Long = 1L, profileId: Long = 7L) =
        ContextTrigger(id = id, profileId = profileId, triggerType = type, triggerValue = value, isEnabled = enabled)

    private fun env(hour: Int, minute: Int, ssid: String? = null, bt: Set<String> = emptySet()) =
        TriggerEnvironment(ZonedDateTime.of(2026, 3, 10, hour, minute, 0, 0, ZoneId.of("UTC")), ssid, bt)

    @Test fun parseSchedule() {
        assertEquals(LocalTime.of(7, 30), ContextTriggerEvaluator.parseSchedule("07:30"))
        assertEquals(LocalTime.of(7, 5), ContextTriggerEvaluator.parseSchedule("7:05"))
        assertEquals(LocalTime.of(0, 0), ContextTriggerEvaluator.parseSchedule("00:00"))
        assertEquals(LocalTime.of(23, 59), ContextTriggerEvaluator.parseSchedule("23:59"))
        assertEquals(LocalTime.of(7, 30), ContextTriggerEvaluator.parseSchedule(" 07:30 "))
        assertNull(ContextTriggerEvaluator.parseSchedule("24:00"))
        assertNull(ContextTriggerEvaluator.parseSchedule("12:60"))
        assertNull(ContextTriggerEvaluator.parseSchedule("abc"))
        assertNull(ContextTriggerEvaluator.parseSchedule(""))
        assertNull(ContextTriggerEvaluator.parseSchedule("7:3:0"))
        assertNull(ContextTriggerEvaluator.parseSchedule("7"))
    }
    @Test fun scheduleExact() {
        assertTrue(ContextTriggerEvaluator.isScheduleDue("07:30", env(7, 30).now))
        assertFalse(ContextTriggerEvaluator.isScheduleDue("07:30", env(7, 31).now))
        assertFalse(ContextTriggerEvaluator.isScheduleDue("07:30", env(6, 30).now))
    }
    @Test fun scheduleWindowAndMidnightWrap() {
        assertTrue(ContextTriggerEvaluator.isScheduleDue("07:30", env(7, 40).now, 15))
        assertFalse(ContextTriggerEvaluator.isScheduleDue("07:30", env(7, 46).now, 15))
        assertFalse(ContextTriggerEvaluator.isScheduleDue("07:30", env(7, 29).now, 15))
        assertTrue(ContextTriggerEvaluator.isScheduleDue("23:55", env(0, 5).now, 15))
        assertFalse(ContextTriggerEvaluator.isScheduleDue("23:55", env(0, 12).now, 15))
    }
    @Test fun invalidScheduleNeverMatches() {
        assertFalse(ContextTriggerEvaluator.isScheduleDue("99:99", env(7, 30).now, 1440))
    }
    @Test fun wifiMatching() {
        val t = trigger(TriggerType.WIFI_SSID, "HomeWiFi")
        assertTrue(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "HomeWiFi")))
        assertTrue(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "homewifi")))
        assertTrue(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "\"HomeWiFi\"")))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "HomeWiFi-5G")))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = null)))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "")))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, ssid = "<unknown ssid>")))
        val quoted = trigger(TriggerType.WIFI_SSID, "\"HomeWiFi\"")
        assertTrue(ContextTriggerEvaluator.matches(quoted, env(10, 0, ssid = "HomeWiFi")))
    }
    @Test fun bluetoothMatching() {
        val t = trigger(TriggerType.BLUETOOTH, "Pixel Buds")
        assertTrue(ContextTriggerEvaluator.matches(t, env(10, 0, bt = setOf("pixel buds"))))
        assertTrue(ContextTriggerEvaluator.matches(t, env(10, 0, bt = setOf("AA:BB:CC:DD:EE:FF", "pixel buds"))))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, bt = setOf("other"))))
        assertFalse(ContextTriggerEvaluator.matches(t, env(10, 0, bt = emptySet())))
        val mac = trigger(TriggerType.BLUETOOTH, "aa:bb:cc:dd:ee:ff")
        assertTrue(ContextTriggerEvaluator.matches(mac, env(10, 0, bt = setOf("AA:BB:CC:DD:EE:FF"))))
    }
    @Test fun disabledNeverMatches() {
        assertFalse(ContextTriggerEvaluator.matches(trigger(TriggerType.WIFI_SSID, "HomeWiFi", enabled = false), env(10, 0, ssid = "HomeWiFi")))
    }
    @Test fun includeScheduleAndWindow() {
        val t = trigger(TriggerType.SCHEDULE, "07:30")
        assertTrue(ContextTriggerEvaluator.matches(t, env(7, 30), scheduleWindowMinutes = 0))
        assertFalse(ContextTriggerEvaluator.matches(t, env(7, 30), includeSchedule = false))
        assertTrue(ContextTriggerEvaluator.matches(t, env(7, 35), scheduleWindowMinutes = 10))
    }
    @Test fun proGating() {
        val t = trigger(TriggerType.WIFI_SSID, "HomeWiFi")
        assertNull(ContextTriggerEvaluator.findMatchingTrigger(listOf(t), isPro = false, environment = env(10, 0, ssid = "HomeWiFi")))
        assertEquals(t, ContextTriggerEvaluator.findMatchingTrigger(listOf(t), isPro = true, environment = env(10, 0, ssid = "HomeWiFi")))
    }
    @Test fun firstEnabledMatchById() {
        val high = trigger(TriggerType.WIFI_SSID, "HomeWiFi", id = 5)
        val low = trigger(TriggerType.WIFI_SSID, "HomeWiFi", id = 2)
        val disabledLow = trigger(TriggerType.WIFI_SSID, "HomeWiFi", id = 1, enabled = false)
        assertEquals(2L, ContextTriggerEvaluator.findMatchingTrigger(listOf(high, low), true, env(10, 0, ssid = "HomeWiFi"))?.id)
        assertEquals(2L, ContextTriggerEvaluator.findMatchingTrigger(listOf(disabledLow, high, low), true, env(10, 0, ssid = "HomeWiFi"))?.id)
        assertNull(ContextTriggerEvaluator.findMatchingTrigger(listOf(high), true, env(10, 0, ssid = "Other")))
    }
}
