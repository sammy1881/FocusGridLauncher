package io.github.bonfiglioalessio.openlauncher.trellis.weather

/** Subtle home-screen mood from time of day + weather code. Pure (unit tested). */
object HomeMood {
    data class Mood(val accentHex: String, val dimBoost: Float, val greeting: String)

    fun mood(hour: Int, weatherCode: Int?, profileAccent: String): Mood {
        val greeting = when {
            hour < 5 -> "Still up?"
            hour < 12 -> "Good morning."
            hour < 18 -> "Good afternoon."
            else -> "Good evening."
        }
        return when {
            weatherCode in listOf(61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) ->
                Mood("#38BDF8", 0.08f, greeting) // rain / storm: sky accent, slightly deeper dim
            weatherCode in listOf(71, 73, 75, 77, 85, 86) ->
                Mood("#A5F3FC", 0.0f, greeting) // snow: icy accent
            weatherCode in listOf(45, 48) ->
                Mood("#94A3B8", 0.12f, greeting) // fog: grey accent, deeper dim
            hour < 7 || hour >= 20 ->
                Mood(profileAccent, 0.05f, greeting) // night: keep profile accent
            else ->
                Mood(profileAccent, 0.0f, greeting)
        }
    }
}
