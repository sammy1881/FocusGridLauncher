package io.github.bonfiglioalessio.openlauncher.ui.settings

import org.junit.Assert.*
import org.junit.Test

class SettingsNavigationTest {
    @Test fun `every category has a unique discoverable resource`() {
        assertEquals(SettingsCategory.entries.size, SettingsCategory.entries.map { it.titleRes }.toSet().size)
        assertTrue(SettingsCategory.entries.contains(SettingsCategory.AGENTS))
        assertTrue(SettingsCategory.entries.contains(SettingsCategory.HOME))
    }
}
