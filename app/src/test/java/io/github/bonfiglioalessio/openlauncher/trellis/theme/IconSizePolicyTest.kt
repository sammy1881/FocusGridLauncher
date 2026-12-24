package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class IconSizePolicyTest {
    @Test fun `percent clamps to 80-125`() {
        assertEquals(80, IconSizeLogic.clampPercent(10))
        assertEquals(125, IconSizeLogic.clampPercent(999))
        assertEquals(100, IconSizeLogic.clampPercent(100))
    }
    @Test fun `scaledDp and pinch stay bounded`() {
        assertEquals(32f, IconSizeLogic.scaledDp(32f, 100), 0.01f)
        assertEquals(40f, IconSizeLogic.scaledDp(32f, 125), 0.01f)
        assertEquals(125, IconSizeLogic.applyPinch(100, 2f))
        assertEquals(80, IconSizeLogic.applyPinch(100, 0.1f))
    }
}
