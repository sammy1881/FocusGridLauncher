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
 * Trellis Weather companion contract: a separate app (module `:weathercompanion`)
 * fetches Open-Meteo data and exposes one row via a content provider. Trellis
 * only reads it — no network, no cache. Returns `null` when the companion is
 * absent, stale (>3h), or the row is invalid.
 */
class WeatherCompanionProvider(private val context: android.content.Context) : WeatherProvider {
    override suspend fun getCurrentWeather(): WeatherNow? = runCatching {
        val uri = android.net.Uri.parse("content://io.github.sammy1881.trellis.weathercompanion.provider/weather")
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (!cursor.moveToFirst()) return@runCatching null
            val temp = cursor.getDouble(cursor.getColumnIndexOrThrow("temp_c"))
            val humidity = cursor.getInt(cursor.getColumnIndexOrThrow("humidity"))
            val wind = cursor.getDouble(cursor.getColumnIndexOrThrow("wind_kmh"))
            val code = cursor.getInt(cursor.getColumnIndexOrThrow("code"))
            val fetchedAt = cursor.getLong(cursor.getColumnIndexOrThrow("fetched_at"))
            if (temp < -60.0 || temp > 60.0 || humidity !in 0..100 || wind < 0.0) return@runCatching null
            if (System.currentTimeMillis() - fetchedAt > 3 * 60 * 60 * 1000L) return@runCatching null
            WeatherNow(temp, humidity, wind, code, fetchedAt)
        }
    }.getOrNull()
}

/** Legacy alias: Breezy contract still experimental, so this always returns `null`. */
class BreezyWeatherProvider : WeatherProvider {
    override suspend fun getCurrentWeather(): WeatherNow? = null
}
