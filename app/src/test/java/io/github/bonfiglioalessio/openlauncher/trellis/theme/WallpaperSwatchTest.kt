package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class WallpaperSwatchTest {
    @Test fun `system swatch fills missing secondary and tertiary`() {
        val swatch = WallpaperColorMath.swatchFromSystem(0xFF336699.toInt(), null, null)
        assertEquals(0xFF336699.toInt(), swatch.primaryArgb)
        assertNotEquals(swatch.primaryArgb, swatch.secondaryArgb)
        assertNotEquals(swatch.primaryArgb, swatch.tertiaryArgb)
    }
}
