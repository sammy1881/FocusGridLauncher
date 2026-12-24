package io.github.bonfiglioalessio.openlauncher.trellis.weather

/**
 * Source of current weather for the Home header. Trellis itself makes **no network
 * calls** and stores no weather cache: implementations read only from a companion
 * app through a documented IPC contract. Return `null` when the companion is
 * absent, sharing is disabled, access is denied, or the response is invalid.
 */
fun interface WeatherProvider {
    suspend fun getCurrentWeather(): WeatherNow?
}

/**
 * Breezy Weather companion contract. Breezy's content provider is still
 * experimental (debug builds only, per
 * https://github.com/breezy-weather/breezy-weather/discussions/2089), so until a
 * production-supported contract exists this provider always returns `null` and
 * the weather header stays disabled. Replace the body with the verified
 * provider query when Breezy documents package/provider, permission/export
 * rules and response schema.
 */
class BreezyWeatherProvider : WeatherProvider {
    override suspend fun getCurrentWeather(): WeatherNow? = null
}
