package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class IconPackPrecedenceTest {
    @Test fun `per-app override beats pack, pack beats style`() {
        assertEquals("override", IconStylePolicy.resolve(true, true, IconStyle.ORIGINAL))
        assertEquals("pack", IconStylePolicy.resolve(false, true, IconStyle.ORIGINAL))
        assertEquals("original", IconStylePolicy.resolve(false, false, IconStyle.ORIGINAL))
        assertEquals("outline", IconStylePolicy.resolve(false, false, IconStyle.OUTLINE))
    }
}
