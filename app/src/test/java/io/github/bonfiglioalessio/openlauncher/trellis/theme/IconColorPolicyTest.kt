package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class IconColorPolicyTest {
    private val swatch = WallpaperSwatch(0xFF3B82F6.toInt(), 0xFF8B5CF6.toInt(), 0xFFFFB300.toInt(), 0xFF11161D.toInt())
    @Test fun `accent source selection`() {
        assertEquals(swatch.primaryArgb, IconColorPolicy.accentArgb(IconAccentMode.WALLPAPER, swatch, 0xFF111111.toInt(), 0xFF222222.toInt()))
        assertEquals(0xFF111111.toInt(), IconColorPolicy.accentArgb(IconAccentMode.CUSTOM, swatch, 0xFF111111.toInt(), 0xFF222222.toInt()))
        assertEquals(0xFF222222.toInt(), IconColorPolicy.accentArgb(IconAccentMode.SYSTEM, swatch, 0xFF111111.toInt(), 0xFF222222.toInt()))
    }
    @Test fun `legible accent reaches contrast`() {
        val accent = IconColorPolicy.legibleAccent(IconAccentMode.CUSTOM, swatch, 0xFF777777.toInt(), 0, 0xFFFFFFFF.toInt())
        assertTrue(WallpaperTheming.contrastRatio(accent, 0xFFFFFFFF.toInt()) >= 4.5)
    }
}
