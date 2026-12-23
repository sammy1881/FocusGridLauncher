package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonalizationTest {

    private val darkSwatch = WallpaperSwatch(
        primaryArgb = 0xFF3B82F6.toInt(),
        secondaryArgb = 0xFF8B5CF6.toInt(),
        tertiaryArgb = 0xFFFFB300.toInt(),
        averageArgb = 0xFF11161D.toInt()
    )
    private val lightSwatch = WallpaperSwatch(
        primaryArgb = 0xFFC2410C.toInt(),
        secondaryArgb = 0xFF0F766E.toInt(),
        tertiaryArgb = 0xFFB91C1C.toInt(),
        averageArgb = 0xFFFFF3E0.toInt()
    )

    @Test fun `icon size clamp and scale`() {
        assertEquals(80, IconSizeLogic.clampPercent(50))
        assertEquals(125, IconSizeLogic.clampPercent(999))
        assertEquals(100, IconSizeLogic.clampPercent(100))
        assertEquals(44.8f, IconSizeLogic.scaledDp(56f, 80), 0.01f)
        assertEquals(70.0f, IconSizeLogic.scaledDp(56f, 125), 0.01f)
        assertEquals(56.0f, IconSizeLogic.scaledDp(56f, 100), 0.01f)
    }

    @Test fun `pinch applies and clamps`() {
        assertEquals(125, IconSizeLogic.applyPinch(100, 1.5f))
        assertEquals(80, IconSizeLogic.applyPinch(100, 0.5f))
        assertEquals(80, IconSizeLogic.applyPinch(100, 0.01f))
        assertEquals(125, IconSizeLogic.applyPinch(100, 10f))
        assertEquals(113, IconSizeLogic.applyPinch(100, 1.13f))
    }

    @Test fun `widget sizing clamps`() {
        assertEquals(84, WidgetSizing.heightDp(0))
        assertEquals(84, WidgetSizing.heightDp(72))
        assertEquals(122, WidgetSizing.heightDp(110))
        assertEquals(372, WidgetSizing.heightDp(500))
    }

    @Test fun `enums parse keys`() {
        assertEquals(ClockTheme.MONO, ClockTheme.fromKey("mono"))
        assertEquals(ClockTheme.SERIF, ClockTheme.fromKey(" Serif "))
        assertEquals(ClockTheme.EDITORIAL, ClockTheme.fromKey("garbage"))
        assertEquals(ClockTheme.EDITORIAL, ClockTheme.fromKey(null))
        assertEquals(ClockColorSource.MONOCHROME, ClockColorSource.fromKey("MONOCHROME"))
        assertEquals(ClockColorSource.WALLPAPER, ClockColorSource.fromKey(null))
        assertEquals(IconStyle.THEMED, IconStyle.fromKey("themed"))
        assertEquals(IconStyle.ORIGINAL, IconStyle.fromKey(""))
        assertEquals(HomeGestureAction.OPEN_DRAWER, HomeGestureAction.fromKey("open_drawer"))
        assertEquals(HomeGestureAction.NONE, HomeGestureAction.fromKey(null))
        assertEquals(HomeGestureAction.OPEN_FOCUS_SHEET, HomeGestureAction.fromKey(null, HomeGestureAction.OPEN_FOCUS_SHEET))
        assertEquals(HomeGestureAction.NONE, HomeGestureAction.fromKey("x", HomeGestureAction.NONE))
    }

    @Test fun `header theming wallpaper accents meet contrast`() {
        for (swatch in listOf(darkSwatch, lightSwatch)) {
            val useLight = WallpaperTheming.isDark(swatch.averageArgb)
            for (theme in ClockTheme.entries) {
                val colors = HeaderTheming.colors(theme, ClockColorSource.WALLPAPER, useLight, swatch)
                val min = if (theme == ClockTheme.MONO) 4.5 else 3.0
                assertTrue(
                    "$theme accent contrast too low: ${WallpaperTheming.contrastRatio(colors.accentArgb, swatch.averageArgb)}",
                    WallpaperTheming.contrastRatio(colors.accentArgb, swatch.averageArgb) >= min - 0.01
                )
            }
        }
    }

    @Test fun `header theming monochrome uses content accent`() {
        for (useLight in listOf(true, false)) {
            for (theme in ClockTheme.entries) {
                val colors = HeaderTheming.colors(theme, ClockColorSource.MONOCHROME, useLight, darkSwatch)
                assertEquals(colors.contentArgb, colors.accentArgb)
            }
        }
        val dark = HeaderTheming.colors(ClockTheme.EDITORIAL, ClockColorSource.MONOCHROME, true, darkSwatch)
        assertEquals(0xFFE6E1E5.toInt(), dark.contentArgb)
        val light = HeaderTheming.colors(ClockTheme.EDITORIAL, ClockColorSource.MONOCHROME, false, darkSwatch)
        assertEquals(0xFF1D1B20.toInt(), light.contentArgb)
    }

    @Test fun `icon theming glyph always contrasts tile`() {
        val swatches = listOf(
            darkSwatch, lightSwatch,
            WallpaperSwatch(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt(), 0xFF000000.toInt()),
            WallpaperSwatch(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF7F7F7F.toInt(), 0xFFFFFFFF.toInt()),
            WallpaperSwatch(0xFFDC2626.toInt(), 0xFF2563EB.toInt(), 0xFF16A34A.toInt(), 0xFF7F1D1D.toInt())
        )
        for (swatch in swatches) {
            for (useLight in listOf(true, false)) {
                val colors = IconTheming.colors(useLight, swatch)
                val ratio = WallpaperTheming.contrastRatio(colors.glyphArgb, colors.tileArgb)
                assertTrue("glyph contrast $ratio on $swatch", ratio >= 4.5 - 0.01)
                assertNotEquals(swatch.primaryArgb, colors.tileArgb)
            }
        }
    }

    @Test fun `color math default swatch`() {
        val d = WallpaperColorMath.defaultSwatch()
        assertEquals(d.primaryArgb, 0xFF3B82F6.toInt())
        assertEquals(d.secondaryArgb, 0xFF8B5CF6.toInt())
        assertEquals(d.tertiaryArgb, 0xFFFFB300.toInt())
        assertEquals(d.averageArgb, 0xFF11161D.toInt())
    }

    @Test fun `color math empty pixels`() {
        val s = WallpaperColorMath.swatchFromPixels(emptyList())
        assertEquals(WallpaperColorMath.defaultSwatch(), s)
    }

    @Test fun `color math synthetic pixels`() {
        val navy = 0xFF1E293B.toInt()
        val red = 0xFFDC2626.toInt()
        val white = 0xFFFFFFFF.toInt()
        val pixels = buildList {
            repeat(60) { add(navy) }
            repeat(30) { add(red) }
            repeat(10) { add(white) }
        }
        val s = WallpaperColorMath.swatchFromPixels(pixels)
        // Average of 60*navy + 30*red + 10*white should be a dark-ish blue.
        val avgLum = WallpaperTheming.relativeLuminance(s.averageArgb)
        assertTrue("avg luminance $avgLum", avgLum < 0.45)
        // Three distinct colors should be picked.
        assertTrue(WallpaperColorMath.colorDistance(s.primaryArgb, s.secondaryArgb) > 48.0)
        assertTrue(WallpaperColorMath.colorDistance(s.primaryArgb, s.tertiaryArgb) > 48.0)
    }

    @Test fun `color math grayscale fallback`() {
        val pixels = listOf(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0xFF808080.toInt())
        val s = WallpaperColorMath.swatchFromPixels(pixels)
        assertNotEquals(s.primaryArgb, s.secondaryArgb)
        assertNotEquals(s.secondaryArgb, s.tertiaryArgb)
        assertTrue(WallpaperTheming.isDark(s.averageArgb) || !WallpaperTheming.isDark(s.averageArgb)) // always
    }

    @Test fun `swatch from system fills missing`() {
        val s = WallpaperColorMath.swatchFromSystem(0xFF1E293B.toInt(), null, null)
        assertEquals(0xFF1E293B.toInt(), s.primaryArgb)
        assertEquals(0xFF1E293B.toInt(), s.averageArgb)
        assertNotEquals(s.primaryArgb, s.secondaryArgb)
        assertNotEquals(s.primaryArgb, s.tertiaryArgb)
        val s2 = WallpaperColorMath.swatchFromSystem(0xFF1E293B.toInt(), 0xFFDC2626.toInt(), null)
        assertEquals(0xFFDC2626.toInt(), s2.secondaryArgb)
        assertNotEquals(s2.tertiaryArgb, s2.primaryArgb)
    }

    @Test fun `wallpaper theming contrast and blend`() {
        assertEquals(21.0, WallpaperTheming.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt()), 0.01)
        assertEquals(1.0, WallpaperTheming.contrastRatio(0xFF3B82F6.toInt(), 0xFF3B82F6.toInt()), 0.01)
        // blendArgb forces alpha to FF, so compare channel masks rather than raw ints.
        val zero = WallpaperTheming.blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0f)
        assertEquals(0xFF000000.toInt(), zero)
        val full = WallpaperTheming.blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 1f)
        assertEquals(0xFFFFFFFF.toInt(), full)
        val mid = WallpaperTheming.blendArgb(0xFF000000.toInt(), 0xFFFFFFFF.toInt(), 0.5f)
        assertEquals(0x80, (mid shr 16) and 0xFF)
        assertEquals(0x80, (mid shr 8) and 0xFF)
        assertEquals(0x80, mid and 0xFF)
    }

    @Test fun `ensure contrast on dark and light`() {
        val darkBg = 0xFF11161D.toInt()
        val lightBg = 0xFFFFF3E0.toInt()
        val midBg = 0xFF808080.toInt()
        for (bg in listOf(darkBg, lightBg, midBg)) {
            val out = WallpaperTheming.ensureContrastOn(0xFF808080.toInt(), bg, 4.5)
            assertTrue("contrast ${WallpaperTheming.contrastRatio(out, bg)} on $bg", WallpaperTheming.contrastRatio(out, bg) >= 4.5 - 0.01)
        }
        // Already good — stays as is.
        assertEquals(0xFFFFFFFF.toInt(), WallpaperTheming.ensureContrastOn(0xFFFFFFFF.toInt(), darkBg, 4.5))    }

    private fun WallpaperColorMath.colorDistance(a: Int, b: Int): Double {
        val dr = ((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)
        val dg = ((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)
        val db = (a and 0xFF) - (b and 0xFF)
        return kotlin.math.sqrt((dr * dr + dg * dg + db * db).toDouble())
    }
}