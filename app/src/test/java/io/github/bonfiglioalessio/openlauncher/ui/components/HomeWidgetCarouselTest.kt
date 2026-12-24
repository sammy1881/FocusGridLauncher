package io.github.bonfiglioalessio.openlauncher.ui.components

import io.github.bonfiglioalessio.openlauncher.data.model.CarouselSlot
import io.github.bonfiglioalessio.openlauncher.data.model.WidgetCarouselHeight
import io.github.bonfiglioalessio.openlauncher.data.model.buildCarouselSlots
import org.junit.Assert.*
import org.junit.Test

class HomeWidgetCarouselTest {
    @Test fun `glance first then widgets in order`() {
        assertEquals(
            listOf(CarouselSlot.Glance, CarouselSlot.Widget(2), CarouselSlot.Widget(3)),
            buildCarouselSlots(hasGlanceContent = true, activeWidgetIds = listOf(2, 3)),
        )
    }
    @Test fun `no slots without widgets`() {
        assertTrue(buildCarouselSlots(hasGlanceContent = true, activeWidgetIds = emptyList()).isEmpty())
        assertTrue(buildCarouselSlots(hasGlanceContent = false, activeWidgetIds = emptyList()).isEmpty())
    }
    @Test fun `carousel height presets are stable`() {
        assertEquals(128, WidgetCarouselHeight.COMPACT.heightDp)
        assertEquals(252, WidgetCarouselHeight.LARGE.heightDp)
    }
}
