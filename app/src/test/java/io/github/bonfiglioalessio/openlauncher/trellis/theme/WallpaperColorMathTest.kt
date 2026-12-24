package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class WallpaperColorMathTest {
    @Test fun `empty pixels fall back to default swatch`() {
        assertEquals(WallpaperColorMath.defaultSwatch(), WallpaperColorMath.swatchFromPixels(emptyList()))
    }
    @Test fun `solid colour averages to itself`() {
        val swatch = WallpaperColorMath.swatchFromPixels(List(10) { 0xFF336699.toInt() })
        assertEquals(0xFF336699.toInt(), swatch.averageArgb)
    }
    @Test fun `contrast ratio is at least 1 and white on black is 21`() {
        assertEquals(21.0, WallpaperTheming.contrastRatio(0xFFFFFFFF.toInt(), 0xFF000000.toInt()), 0.01)
        assertTrue(WallpaperTheming.contrastRatio(0xFF336699.toInt(), 0xFF336699.toInt()) >= 1.0)
    }
}
