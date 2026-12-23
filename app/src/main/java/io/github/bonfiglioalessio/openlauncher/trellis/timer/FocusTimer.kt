package io.github.bonfiglioalessio.openlauncher.trellis.timer

/** Pure focus-timer maths (unit tested on the JVM). */
object FocusTimer {
    fun clampMinutes(minutes: Int): Int = minutes.coerceIn(1, 240)
    fun totalSeconds(minutes: Int): Int = clampMinutes(minutes) * 60
    fun isExpired(remainingSeconds: Int): Boolean = remainingSeconds <= 0
    fun formatRemaining(remainingSeconds: Int): String {
        val safe = remainingSeconds.coerceAtLeast(0)
        return "%02d:%02d".format(safe / 60, safe % 60)
    }
}
