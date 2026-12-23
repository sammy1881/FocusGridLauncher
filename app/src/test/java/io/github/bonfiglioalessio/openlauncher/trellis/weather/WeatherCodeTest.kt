package io.github.bonfiglioalessio.openlauncher.trellis.weather

import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherCodeTest {
    @Test fun describe() {
        assertEquals("Clear sky", WeatherCode.describe(0))
        assertEquals("Rain", WeatherCode.describe(63))
        assertEquals("Snow", WeatherCode.describe(71))
        assertEquals("Thunderstorm", WeatherCode.describe(95))
        assertEquals("Unknown", WeatherCode.describe(999))
    }
    @Test fun icon() {
        assertEquals("☀", WeatherCode.icon(0))
        assertEquals("🌧", WeatherCode.icon(63))
        assertEquals("🌨", WeatherCode.icon(71))
    }
}
