package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.*
import org.junit.Test

class WidgetPlacementMigrationTest {
    @Test fun `migration preserves ids order and caps at max`() {
        val migrated = migrateLegacyWidgets((1..12).map { StoredHomeWidget(it, "com.$it", 0L) })
        assertEquals(8, migrated.size); assertEquals((1..8).toList(), migrated.map { it.appWidgetId })
    }
    @Test fun `parse rejects malformed v2 tokens`() {
        assertTrue(parseWidgetPlacements("v2|1|com.a|0|0|9|128").isEmpty())
        assertTrue(parseWidgetPlacements("junk").isEmpty())
    }
}
