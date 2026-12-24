package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class ThemePresetTest {
    @Test fun `presets are distinct and apply as single draft`() {
        val editorial = ThemeDraft(clockTheme = ClockTheme.EDITORIAL)
        val mono = ThemeDraft(clockTheme = ClockTheme.MONO, iconStyle = IconStyle.THEMED)
        assertNotEquals(editorial, mono)
        assertEquals(mono, mono.applyTo(editorial))
    }
}
