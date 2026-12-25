package io.github.sammy1881.trellis.weathercompanion

import android.content.Context
import android.location.LocationManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL

/** Fetches current weather from Open-Meteo (no key) for the last known coarse location. */
object WeatherFetcher {
    suspend fun refresh(context: Context): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return@runCatching false
            val loc = runCatching {
                lm.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            }.getOrNull() ?: return@runCatching false
            val url = "https://api.open-meteo.com/v1/forecast?latitude=${loc.latitude}&longitude=${loc.longitude}" +
                "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m&wind_speed_unit=kmh"
            val json = URL(url).openConnection().apply {
                connectTimeout = 10_000; readTimeout = 10_000
            }.getInputStream().bufferedReader().use { it.readText() }
            val current = JSONObject(json).getJSONObject("current")
            WeatherCache.save(
                context,
                current.getDouble("temperature_2m"),
                current.getInt("relative_humidity_2m"),
                current.getDouble("wind_speed_10m"),
                current.getInt("weather_code"),
            )
            true
        }.getOrDefault(false)
    }
}
