package io.github.bonfiglioalessio.openlauncher.trellis.weather

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertNull
import org.junit.Test

class WeatherProviderResultTest {
    @Test
    fun `Breezy provider returns null until a production contract exists`() = runTest {
        assertNull(BreezyWeatherProvider().getCurrentWeather())
    }
}
