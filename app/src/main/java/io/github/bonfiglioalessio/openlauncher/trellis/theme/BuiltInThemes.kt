package io.github.bonfiglioalessio.openlauncher.trellis.theme

/** A curated built-in theme: one tap applies wallpaper (day/night), icon style, shape, accent and clock theme. */
data class BuiltInTheme(
    val id: String,
    val name: String,
    val category: String,
    val dayWallpaperId: String,
    val nightWallpaperId: String? = null,
    val iconStyle: IconStyle,
    val iconShape: String = "none",
    val accentMode: IconAccentMode = IconAccentMode.WALLPAPER,
    val clockTheme: ClockTheme = ClockTheme.EDITORIAL,
    val pitchBlack: Boolean = false,
) {
    val isDynamic: Boolean get() = nightWallpaperId != null

    /** Day 06:00–19:59, night otherwise. Static themes always resolve to [dayWallpaperId]. */
    fun wallpaperIdForHour(hourOfDay: Int): String =
        if (isDynamic && (hourOfDay < 6 || hourOfDay >= 20)) nightWallpaperId!! else dayWallpaperId
}

object BuiltInThemes {
    val entries: List<BuiltInTheme> = listOf(
        // Nature / landscape
        BuiltInTheme("dawn-nature", "Dawn Nature", "Nature", "mountain_sunrise", "nightsky", IconStyle.THEMED, "squircle", clockTheme = ClockTheme.EDITORIAL),
        BuiltInTheme("sunrise", "Sunrise", "Nature", "mountain_sunrise", "nightsky", IconStyle.TINTED, "rounded_square"),
        BuiltInTheme("sunset", "Sunset", "Nature", "sunset", "nightsky", IconStyle.TINTED, "rounded_square", clockTheme = ClockTheme.SERIF),
        BuiltInTheme("forest", "Forest", "Nature", "forest", "nightsky", IconStyle.THEMED, "circle", clockTheme = ClockTheme.SERIF),
        BuiltInTheme("ocean", "Ocean", "Nature", "ocean", "nightsky", IconStyle.TINTED, "squircle", clockTheme = ClockTheme.MINIMAL),
        BuiltInTheme("meadow", "Meadow", "Nature", "field", "nightsky", IconStyle.ORIGINAL, "none"),
        BuiltInTheme("desert", "Desert", "Nature", "desert", "nightsky", IconStyle.FLAT, "rounded_square", clockTheme = ClockTheme.MONO),
        BuiltInTheme("aurora", "Aurora", "Nature", "aurora", "nightsky", IconStyle.THEMED, "squircle", clockTheme = ClockTheme.MONO),
        // Abstract / gradient
        BuiltInTheme("dusk", "Dusk", "Abstract", "mist", "nightsky", IconStyle.OUTLINE, "squircle", clockTheme = ClockTheme.MINIMAL),
        BuiltInTheme("ink", "Ink", "Abstract", "nightsky", "nightsky", IconStyle.OUTLINE, "circle", clockTheme = ClockTheme.SERIF, pitchBlack = true),
        BuiltInTheme("mist", "Mist", "Abstract", "mist", "nightsky", IconStyle.GLASS, "squircle", clockTheme = ClockTheme.MINIMAL),
        BuiltInTheme("nightsky", "Night Sky", "Abstract", "nightsky", "nightsky", IconStyle.DOTS, "circle", clockTheme = ClockTheme.MONO, pitchBlack = true),
        // Minimal / icon-focused
        BuiltInTheme("dots", "Dots", "Minimal", "field", "nightsky", IconStyle.DOTS, "circle", clockTheme = ClockTheme.MINIMAL),
        BuiltInTheme("glass", "Glass", "Minimal", "mist", "nightsky", IconStyle.GLASS, "squircle", clockTheme = ClockTheme.EDITORIAL),
        BuiltInTheme("neo", "Neo", "Minimal", "field", "nightsky", IconStyle.NEO, "squircle", clockTheme = ClockTheme.MINIMAL),
        BuiltInTheme("flat", "Flat", "Minimal", "mountain_sunrise", "sunset", IconStyle.FLAT, "rounded_square", clockTheme = ClockTheme.MONO),
        BuiltInTheme("squircle", "Squircle", "Minimal", "mountain_sunrise", "nightsky", IconStyle.SQUIRCLE, "squircle", clockTheme = ClockTheme.EDITORIAL),
        BuiltInTheme("circle", "Circle", "Minimal", "ocean", "nightsky", IconStyle.CIRCLE, "circle", clockTheme = ClockTheme.SERIF),
    )

    fun find(id: String?): BuiltInTheme? = entries.firstOrNull { it.id == id }

    /** Dynamic themes (day/night) first, then the rest — stable order. */
    fun ordered(): List<BuiltInTheme> = entries.sortedWith(compareByDescending<BuiltInTheme> { it.isDynamic }.thenBy { it.name })
}
