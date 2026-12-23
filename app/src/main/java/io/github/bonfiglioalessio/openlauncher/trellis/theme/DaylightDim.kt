package io.github.bonfiglioalessio.openlauncher.trellis.theme

/** Time-of-day wallpaper dimming: darker at night, lighter in daylight. Pure (unit tested). */
object DaylightDim {
    /** Night = 21:00–06:59. Returns the effective dim alpha for [base] profile dim. */
    fun alphaForHour(hour: Int, base: Float): Float {
        val h = hour.mod(24)
        val isNight = h >= 21 || h < 7
        return if (isNight) (base + 0.20f).coerceIn(0f, 0.85f) else base.coerceIn(0f, 0.85f)
    }
}
