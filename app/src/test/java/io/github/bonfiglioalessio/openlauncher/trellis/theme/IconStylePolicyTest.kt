package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class IconStylePolicyTest {
    @Test fun `per-app override wins over pack and style`() {
        assertEquals("override", IconStylePolicy.resolve(true, true, IconStyle.THEMED))
        assertEquals("pack", IconStylePolicy.resolve(false, true, IconStyle.THEMED))
        assertEquals("themed", IconStylePolicy.resolve(false, false, IconStyle.THEMED))
    }
    @Test fun `missing monochrome falls back to original`() {
        assertEquals("original", IconStylePolicy.fallbackForMissingMonochrome(IconStyle.THEMED))
        assertEquals("original", IconStylePolicy.fallbackForMissingMonochrome(IconStyle.OUTLINE))
        assertEquals("tinted", IconStylePolicy.fallbackForMissingMonochrome(IconStyle.TINTED))
    }
    @Test fun `cache key includes style and accent`() {
        assertEquals("themed|custom", IconStylePolicy.cacheKey(IconStyle.THEMED, "custom"))
    }
}
