package io.github.bonfiglioalessio.openlauncher.trellis.theme

import kotlin.math.abs
import kotlin.math.roundToInt

/** Header style for the home clock / date / weather block. Pure — no Android imports. */
enum class ClockTheme(val label: String, val description: String) {
    EDITORIAL("Editorial", "Big light clock, caps date, inline weather"),
    MINIMAL("Minimal", "Centered clock with wallpaper-accent date"),
    SERIF("Serif", "Elegant serif clock and italic date"),
    MONO("Mono", "Monospaced clock tinted from the wallpaper");

    companion object {
        fun fromKey(key: String?, fallback: ClockTheme = EDITORIAL): ClockTheme =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: fallback
    }
}

/** Where the clock accent colour comes from. */
enum class ClockColorSource(val label: String) {
    WALLPAPER("Wallpaper colours"),
    MONOCHROME("Monochrome");

    companion object {
        fun fromKey(key: String?, fallback: ClockColorSource = WALLPAPER): ClockColorSource =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: fallback
    }
}

/** App-icon rendering style. Non-ORIGINAL styles are Pro and derive colours from the wallpaper. */
enum class IconStyle(val label: String, val description: String) {
    ORIGINAL("Original", "App icons as provided by the system or icon pack"),
    TINTED("Tinted", "App icon on a wallpaper-tinted tile"),
    THEMED("Themed", "Monochrome glyph tinted from the wallpaper"),
    OUTLINE("Outline", "Outline glyph on a clear tile"),
    DOTS("Dots", "Minimal dot-style tile with a small glyph"),
    GLASS("Glass", "Translucent frosted tile with a small glyph"),
    NEO("Neo", "Soft neumorphic light tile"),
    FLAT("Flat", "Solid accent tile with a small glyph"),
    SQUIRCLE("Squircle", "Squircle-clipped icon on a tinted tile"),
    CIRCLE("Circle", "Circle-clipped icon on a tinted tile");

    companion object {
        fun fromKey(key: String?, fallback: IconStyle = ORIGINAL): IconStyle =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: fallback
    }
}

/** What a home gesture (swipe or double tap) does. */
enum class HomeGestureAction(val label: String) {
    NONE("Off"),
    OPEN_DRAWER("App drawer"),
    OPEN_FOCUS_SHEET("Focus sheet"),
    OPEN_SETTINGS("Settings");

    companion object {
        fun fromKey(key: String?, fallback: HomeGestureAction = NONE): HomeGestureAction =
            entries.firstOrNull { it.name.equals(key?.trim(), ignoreCase = true) } ?: fallback
    }
}

/** Pure icon-size scaling (80–125%). */
object IconSizeLogic {
    const val MIN_PERCENT = 80
    const val MAX_PERCENT = 125
    const val DEFAULT_PERCENT = 100

    fun clampPercent(percent: Int): Int = percent.coerceIn(MIN_PERCENT, MAX_PERCENT)

    fun scaledDp(baseDp: Float, percent: Int): Float = baseDp * clampPercent(percent) / 100f

    fun applyPinch(basePercent: Int, zoom: Float): Int =
        clampPercent((clampPercent(basePercent) * zoom.coerceIn(0.25f, 4f)).roundToInt())
}

/** Pure widget height sizing from provider minHeight. */
object WidgetSizing {
    const val MIN_HEIGHT_DP = 84
    const val MAX_HEIGHT_DP = 372

    fun heightDp(providerMinHeightDp: Int): Int =
        (providerMinHeightDp.coerceIn(72, 360) + 12).coerceIn(MIN_HEIGHT_DP, MAX_HEIGHT_DP)
}

/** Header colours derived from theme + colour source + wallpaper swatch. Pure. */
object HeaderTheming {

    data class HeaderColors(
        val contentArgb: Int,
        val mutedArgb: Int,
        val accentArgb: Int
    )

    fun colors(
        theme: ClockTheme,
        source: ClockColorSource,
        useLightText: Boolean,
        swatch: WallpaperSwatch
    ): HeaderColors {
        val content = if (useLightText) 0xFFE6E1E5.toInt() else 0xFF1D1B20.toInt()
        val muted = if (useLightText) 0xFFCAC4D0.toInt() else 0xFF49454F.toInt()
        if (source == ClockColorSource.MONOCHROME) {
            return HeaderColors(content, muted, content)
        }
        val candidate = when (theme) {
            ClockTheme.EDITORIAL -> swatch.primaryArgb
            ClockTheme.MINIMAL -> swatch.secondaryArgb
            ClockTheme.SERIF -> swatch.tertiaryArgb
            ClockTheme.MONO -> swatch.primaryArgb
        }
        val minContrast = if (theme == ClockTheme.MONO) 4.5 else 3.0
        val accent = WallpaperTheming.ensureContrastOn(candidate, swatch.averageArgb, minContrast)
        return HeaderColors(content, muted, accent)
    }
}

/** Icon tile + glyph colours derived from the wallpaper swatch. Pure. */
object IconTheming {

    data class IconColors(
        val tileArgb: Int,
        val tileAltArgb: Int,
        val glyphArgb: Int
    )

    fun colors(useLightText: Boolean, swatch: WallpaperSwatch): IconColors {
        val surface = if (useLightText) 0xFF211F26.toInt() else 0xFFF2F0F4.toInt()
        val tile = WallpaperTheming.blendArgb(swatch.primaryArgb, surface, 0.72f)
        val tileAlt = WallpaperTheming.blendArgb(swatch.secondaryArgb, surface, 0.72f)
        val best = listOf(swatch.primaryArgb, swatch.secondaryArgb, swatch.tertiaryArgb)
            .maxByOrNull { WallpaperTheming.contrastRatio(it, tile) }
            ?: swatch.primaryArgb
        val glyph = WallpaperTheming.ensureContrastOn(best, tile, 4.5)
        return IconColors(tile, tileAlt, glyph)
    }
}
/** Precedence: per-app override > selected pack > selected style. */
object IconStylePolicy {
    fun resolve(perAppOverride: Boolean, packSelected: Boolean, style: IconStyle): String = when {
        perAppOverride -> "override"
        packSelected -> "pack"
        style == IconStyle.ORIGINAL -> "original"
        else -> style.name.lowercase()
    }
    fun fallbackForMissingMonochrome(style: IconStyle): String = when (style) {
        IconStyle.THEMED, IconStyle.OUTLINE, IconStyle.DOTS, IconStyle.GLASS, IconStyle.NEO, IconStyle.FLAT, IconStyle.SQUIRCLE, IconStyle.CIRCLE -> "original"
        else -> style.name.lowercase()
    }
    fun cacheKey(style: IconStyle, accentMode: String): String = "${style.name.lowercase()}|$accentMode"
}

enum class IconAccentMode(val id: String) {
    WALLPAPER("wallpaper"), SYSTEM("system"), CUSTOM("custom");
    companion object {
        fun fromId(id: String?): IconAccentMode = entries.firstOrNull { it.id == id } ?: WALLPAPER
    }
}

object IconColorPolicy {
    fun accentArgb(mode: IconAccentMode, swatch: WallpaperSwatch, customArgb: Int, systemArgb: Int): Int = when (mode) {
        IconAccentMode.WALLPAPER -> swatch.primaryArgb
        IconAccentMode.SYSTEM -> systemArgb
        IconAccentMode.CUSTOM -> customArgb
    }
    fun legibleAccent(mode: IconAccentMode, swatch: WallpaperSwatch, customArgb: Int, systemArgb: Int, backgroundArgb: Int): Int =
        WallpaperTheming.ensureContrastOn(accentArgb(mode, swatch, customArgb, systemArgb), backgroundArgb, 4.5)
}
