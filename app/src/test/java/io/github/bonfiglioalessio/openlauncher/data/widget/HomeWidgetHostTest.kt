package io.github.bonfiglioalessio.openlauncher.data.widget

import android.appwidget.AppWidgetManager
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class HomeWidgetHostTest {
    @Test fun `size options carry measured width and height`() {
        val options = buildWidgetSizeOptions(200, 128, sdkInt = 31)
        assertEquals(200, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH))
        assertEquals(128, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT))
        assertEquals(200, options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH))
    }
    @Test fun `shouldApplyHostViewSize only on change`() {
        val manager = HomeWidgetHostManager(RuntimeEnvironment.getApplication())
        assertTrue(manager.shouldApplyHostViewSize(7, 200, 128))
        assertFalse(manager.shouldApplyHostViewSize(7, 200, 128))
        assertTrue(manager.shouldApplyHostViewSize(7, 220, 128))
        assertFalse(manager.shouldApplyHostViewSize(7, 0, 128))
    }
    @Test fun `add is blocked at max and when pending`() {
        assertTrue(canStartAddWidget(hasPendingOp = false, currentWidgetCount = 7))
        assertFalse(canStartAddWidget(hasPendingOp = false, currentWidgetCount = 8))
        assertFalse(canStartAddWidget(hasPendingOp = true, currentWidgetCount = 1))
    }
    @Test fun `cell span heuristic is bounded`() {
        assertEquals(1, estimateWidgetCellSpan(0))
        assertEquals(4, estimateWidgetCellSpan(9999))
    }
}
