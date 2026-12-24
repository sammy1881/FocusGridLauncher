package io.github.bonfiglioalessio.openlauncher.data.model

import io.github.bonfiglioalessio.openlauncher.trellis.theme.WidgetSizing
import org.junit.Assert.*
import org.junit.Test

class WidgetSizingTest {
    @Test fun `height respects min and max`() {
        assertEquals(84, WidgetSizing.heightDp(10))
        assertEquals(372, WidgetSizing.heightDp(9999))
        assertTrue(WidgetSizing.heightDp(150) in 84..372)
    }
    @Test fun `carousel heights are ordered and fallback is medium`() {
        assertTrue(WidgetCarouselHeight.COMPACT.heightDp < WidgetCarouselHeight.MEDIUM.heightDp)
        assertTrue(WidgetCarouselHeight.MEDIUM.heightDp < WidgetCarouselHeight.LARGE.heightDp)
        assertEquals(WidgetCarouselHeight.MEDIUM, WidgetCarouselHeight.fromId("unknown"))
        assertEquals(WidgetCarouselHeight.MEDIUM, WidgetCarouselHeight.fromId(null))
    }
}
