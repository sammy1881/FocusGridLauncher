package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.*
import org.junit.Test

class WidgetPlacementTest {
    @Test fun `serialize round-trips v2 placements`() {
        val placements = listOf(WidgetPlacement(1, "com.a", 0L, 0, 1, 128), WidgetPlacement(2, "com.b", 10L, 1, 2, 184))
        assertEquals(placements, parseWidgetPlacements(serializeWidgetPlacements(placements)))
    }
    @Test fun `two span-1 widgets share a row, span-2 is full width`() {
        val rows = layoutWidgetRows(listOf(WidgetPlacement(1, "a", 0L, 0, 1, 128), WidgetPlacement(2, "b", 0L, 0, 1, 128), WidgetPlacement(3, "c", 0L, 1, 2, 184)))
        assertEquals(2, rows.size); assertEquals(2, rows[0].size); assertEquals(1, rows[1].size)
    }
    @Test fun `legacy migration keeps ids and order full width`() {
        val migrated = migrateLegacyWidgets(listOf(StoredHomeWidget(5, "com.a", 0L), StoredHomeWidget(6, "com.b", 10L)))
        assertEquals(listOf(5, 6), migrated.map { it.appWidgetId }); assertTrue(migrated.all { it.columnSpan == 2 })
    }
    @Test fun `height clamps to min and max`() {
        assertEquals(84, WidgetPlacement(1, "a", 0L, heightDp = 10).clampedHeight(84).heightDp)
        assertEquals(372, WidgetPlacement(1, "a", 0L, heightDp = 999).clampedHeight(84).heightDp)
    }
}
