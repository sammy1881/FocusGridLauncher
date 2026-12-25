package io.github.sammy1881.trellis.weathercompanion

import android.content.Context

/** Local cache of the last fetched weather row, exposed via [WeatherContentProvider]. */
object WeatherCache {
    private const val PREFS = "weather_cache"
    fun save(context: Context, tempC: Double, humidity: Int, windKmh: Double, code: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("temp_c", tempC.toFloat())
            .putInt("humidity", humidity)
            .putFloat("wind_kmh", windKmh.toFloat())
            .putInt("code", code)
            .putLong("fetched_at", System.currentTimeMillis())
            .apply()
    }
    fun read(context: Context): Map<String, Any?>? {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (!p.contains("fetched_at")) return null
        return mapOf(
            "temp_c" to p.getFloat("temp_c", 0f).toDouble(),
            "humidity" to p.getInt("humidity", 0),
            "wind_kmh" to p.getFloat("wind_kmh", 0f).toDouble(),
            "code" to p.getInt("code", -1),
            "fetched_at" to p.getLong("fetched_at", 0L),
        )
    }
}
