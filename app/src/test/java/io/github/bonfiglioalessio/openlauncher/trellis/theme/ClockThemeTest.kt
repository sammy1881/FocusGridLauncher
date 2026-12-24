package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class ClockThemeTest {
    @Test fun `fromKey is case-insensitive with fallback`() {
        assertEquals(ClockTheme.SERIF, ClockTheme.fromKey("serif"))
        assertEquals(ClockTheme.EDITORIAL, ClockTheme.fromKey("unknown"))
        assertEquals(ClockTheme.EDITORIAL, ClockTheme.fromKey(null))
    }
    @Test fun `header theming respects monochrome source`() {
        val swatch = WallpaperColorMath.defaultSwatch()
        val colors = HeaderTheming.colors(ClockTheme.MONO, ClockColorSource.MONOCHROME, useLightText = true, swatch)
        assertEquals(colors.contentArgb, colors.accentArgb)
    }
}
