package io.github.bonfiglioalessio.openlauncher.trellis.theme

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Adaptive theme decision derived from the wallpaper colours. */
data class WallpaperPalette(
    val useLightText: Boolean,
    val isDarkWallpaper: Boolean,
    val primaryArgb: Int?
)

/**
 * A four-colour summary of the wallpaper used to drive header accents, icon tiles and glyphs.
 * Pure Int ARGB values so the maths stays unit-testable on the JVM.
 */
data class WallpaperSwatch(
    val primaryArgb: Int,
    val secondaryArgb: Int,
    val tertiaryArgb: Int,
    val averageArgb: Int
)

/**
 * Pure colour maths for wallpaper-adaptive light/dark contrast.
 * Kept free of Android framework calls so it can be unit tested on the JVM.
 */
object WallpaperTheming {

    private const val DARK_LUMINANCE_THRESHOLD = 0.45

    /** WCAG relative luminance of an ARGB colour, in [0, 1]. */
    fun relativeLuminance(argb: Int): Double {
        val r = linearize((argb shr 16) and 0xFF)
        val g = linearize((argb shr 8) and 0xFF)
        val b = linearize(argb and 0xFF)
        return 0.2126 * r + 0.7152 * g + 0.0722 * b
    }

    fun isDark(argb: Int): Boolean = relativeLuminance(argb) < DARK_LUMINANCE_THRESHOLD

    /**
     * Dark wallpapers get light text + a dark Material colour scheme;
     * light wallpapers get dark text + a light colour scheme.
     * When WallpaperManager returns no colours we default to light text on a dark scheme.
     */
    fun fromPrimary(primaryArgb: Int?): WallpaperPalette {
        if (primaryArgb == null) {
            return WallpaperPalette(useLightText = true, isDarkWallpaper = true, primaryArgb = null)
        }
        val dark = isDark(primaryArgb)
        return WallpaperPalette(
            useLightText = dark,
            isDarkWallpaper = dark,
            primaryArgb = primaryArgb
        )
    }

    /** Picks white or near-black text for the given opaque background colour. */
    fun contrastTextArgb(backgroundArgb: Int): Int =
        if (isDark(backgroundArgb)) 0xFFFFFFFF.toInt() else 0xFF111111.toInt()

    /** Parses `#RRGGBB` or `#AARRGGBB`; returns [fallbackArgb] when invalid. */
    fun parseAccentHex(hex: String?, fallbackArgb: Int = 0xFF3B82F6.toInt()): Int {
        val cleaned = hex?.trim()?.removePrefix("#") ?: return fallbackArgb
        val expanded = when (cleaned.length) {
            6 -> "FF$cleaned"
            8 -> cleaned
            else -> return fallbackArgb
        }
        return expanded.toLongOrNull(16)?.toInt() ?: fallbackArgb
    }

    /** True when [hex] is a valid `#RRGGBB` or `#AARRGGBB` accent colour. */
    fun isValidAccentHex(hex: String?): Boolean {
        val cleaned = hex?.trim()?.removePrefix("#") ?: return false
        if (cleaned.length != 6 && cleaned.length != 8) return false
        return cleaned.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }
    }

    private fun linearize(channel: Int): Double {
        val s = channel.coerceIn(0, 255) / 255.0
        return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
    }

    /** WCAG contrast ratio between two opaque colours (>= 1). */
    fun contrastRatio(fgArgb: Int, bgArgb: Int): Double {
        val hi = maxOf(relativeLuminance(fgArgb), relativeLuminance(bgArgb))
        val lo = minOf(relativeLuminance(fgArgb), relativeLuminance(bgArgb))
        return (hi + 0.05) / (lo + 0.05)
    }

    /** Linear blend [from]→[to]; [fraction] 0 keeps [from], 1 returns [to] (alpha forced to FF). */
    fun blendArgb(from: Int, to: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        fun channel(shift: Int): Int {
            val a = (from ushr shift) and 0xFF
            val b = (to ushr shift) and 0xFF
            return (a + (b - a) * f).roundToInt().coerceIn(0, 255)
        }
        return (0xFF shl 24) or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    /**
     * Nudges [fgArgb] toward white or black (whichever reaches the best contrast on [bgArgb])
     * until the WCAG contrast ratio reaches [minContrast], or until that is unreachable.
     */
    fun ensureContrastOn(fgArgb: Int, bgArgb: Int, minContrast: Double = 4.5): Int {
        if (contrastRatio(fgArgb, bgArgb) >= minContrast) return fgArgb
        val lightTarget = 0xFFFFFFFF.toInt()
        val darkTarget = 0xFF111111.toInt()
        val target = if (contrastRatio(lightTarget, bgArgb) >= contrastRatio(darkTarget, bgArgb)) lightTarget else darkTarget
        if (contrastRatio(target, bgArgb) < minContrast) return target
        var lo = 0f
        var hi = 1f
        var best = target
        repeat(20) {
            val mid = (lo + hi) / 2f
            val candidate = blendArgb(fgArgb, target, mid)
            if (contrastRatio(candidate, bgArgb) >= minContrast) {
                best = candidate
                hi = mid
            } else {
                lo = mid
            }
        }
        return best
    }
}

/**
 * Pure colour maths that turns sampled wallpaper pixels into a [WallpaperSwatch] — the average
 * colour plus up to three visually distinct vivid buckets. No Android calls, so it is unit tested.
 */
object WallpaperColorMath {

    private const val DISTINCT_DISTANCE = 48.0

    fun defaultSwatch(): WallpaperSwatch = WallpaperSwatch(
        primaryArgb = 0xFF3B82F6.toInt(),
        secondaryArgb = 0xFF8B5CF6.toInt(),
        tertiaryArgb = 0xFFFFB300.toInt(),
        averageArgb = 0xFF11161D.toInt()
    )

    /** Swatch from raw sampled ARGB pixels (empty input → [defaultSwatch]). */
    fun swatchFromPixels(pixels: List<Int>): WallpaperSwatch {
        if (pixels.isEmpty()) return defaultSwatch()
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
        val buckets = HashMap<Int, Bucket>()
        for (px in pixels) {
            val r = (px shr 16) and 0xFF
            val g = (px shr 8) and 0xFF
            val b = px and 0xFF
            sumR += r; sumG += g; sumB += b
            val key = ((r ushr 4) shl 8) or ((g ushr 4) shl 4) or (b ushr 4)
            val bucket = buckets.getOrPut(key) { Bucket() }
            bucket.count++
            bucket.sumR += r; bucket.sumG += g; bucket.sumB += b
        }
        val average = averageOf(sumR, sumG, sumB, pixels.size)
        val ranked = buckets.values
            .map { bucket ->
                val r = (bucket.sumR / bucket.count).toInt()
                val g = (bucket.sumG / bucket.count).toInt()
                val b = (bucket.sumB / bucket.count).toInt()
                val argb = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                val maxChannel = maxOf(r, g, b)
                val minChannel = minOf(r, g, b)
                val saturation = if (maxChannel == 0) 0.0 else (maxChannel - minChannel) / maxChannel.toDouble()
                val score = bucket.count * (0.35 + saturation * 1.4 + (if (WallpaperTheming.isDark(argb)) 0.15 else 0.0))
                argb to score
            }
            .sortedByDescending { it.second }

        val picked = ArrayList<Int>(3)
        for ((argb, _) in ranked) {
            if (picked.none { colorDistance(it, argb) < DISTINCT_DISTANCE }) picked.add(argb)
            if (picked.size == 3) break
        }
        val primary = picked.getOrNull(0) ?: average
        val secondary = picked.getOrNull(1) ?: contrastFallback(primary, average)
        val tertiary = picked.getOrNull(2) ?: contrastFallback(primary, average, flip = true)
        return WallpaperSwatch(primary, secondary, tertiary, average)
    }

    /** System wallpaper colours (secondary/tertiary may be null on older devices). */
    fun swatchFromSystem(primary: Int, secondary: Int?, tertiary: Int?): WallpaperSwatch {
        val base = opaque(primary)
        val avg = base
        val sec = secondary?.let { opaque(it) } ?: contrastFallback(base, avg)
        val ter = tertiary?.let { opaque(it) } ?: contrastFallback(base, avg, flip = true)
        return WallpaperSwatch(base, sec, ter, avg)
    }

    private fun opaque(argb: Int): Int = (0xFF shl 24) or (argb and 0xFFFFFF)

    private fun averageOf(sumR: Long, sumG: Long, sumB: Long, n: Int): Int {
        if (n <= 0) return defaultSwatch().averageArgb
        return (0xFF shl 24) or
            ((sumR / n).toInt().coerceIn(0, 255) shl 16) or
            ((sumG / n).toInt().coerceIn(0, 255) shl 8) or
            (sumB / n).toInt().coerceIn(0, 255)
    }

    private fun contrastFallback(primary: Int, background: Int, flip: Boolean = false): Int {
        val target = if (flip) {
            if (WallpaperTheming.isDark(background)) 0xFF111111.toInt() else 0xFFFFFFFF.toInt()
        } else {
            if (WallpaperTheming.isDark(background)) 0xFFFFFFFF.toInt() else 0xFF111111.toInt()
        }
        return WallpaperTheming.blendArgb(primary, target, 0.55f)
    }

    private fun colorDistance(a: Int, b: Int): Double {
        val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val db = (a and 0xFF) - (b and 0xFF)
        return sqrt((dr * dr + dg * dg + db * db).toDouble())
    }

    private class Bucket {
        var count = 0
        var sumR = 0L
        var sumG = 0L
        var sumB = 0L
    }
}
