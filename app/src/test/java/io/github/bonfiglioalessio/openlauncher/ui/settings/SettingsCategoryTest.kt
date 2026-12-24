package io.github.bonfiglioalessio.openlauncher.ui.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsCategoryTest {

    @Test
    fun `categories are ordered into seven distinct groups with unique resources`() {
        val entries = SettingsCategory.entries
        assertEquals(
            listOf(
                SettingsCategory.APPEARANCE,
                SettingsCategory.HOME,
                SettingsCategory.FOCUS_PROFILES,
                SettingsCategory.CONTEXT_TRIGGERS,
                SettingsCategory.NAVIGATION_AND_SEARCH,
                SettingsCategory.SYSTEM_AND_BACKUP,
                SettingsCategory.AGENTS,
            ),
            entries,
        )
        assertEquals(entries.size, entries.map { it.titleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.subtitleRes }.toSet().size)
        assertEquals(entries.size, entries.map { it.iconRes }.toSet().size)
    }

    @Test
    fun `needsAttention is false for every category when no permissions are missing`() {
        SettingsCategory.entries.forEach { category ->
            assertFalse(
                category.needsAttention(
                    notifAccessMissing = false,
                    accessibilityMissing = false,
                    contactsPermissionMissing = false,
                ),
            )
        }
    }

    @Test
    fun `needsAttention flags only Home when notification access is missing`() {
        assertTrue(
            SettingsCategory.HOME.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = false,
                contactsPermissionMissing = false,
            ),
        )
        assertFalse(
            SettingsCategory.APPEARANCE.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = true,
                contactsPermissionMissing = true,
            ),
        )
        assertFalse(
            SettingsCategory.NAVIGATION_AND_SEARCH.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = false,
                contactsPermissionMissing = false,
            ),
        )
        assertFalse(
            SettingsCategory.SYSTEM_AND_BACKUP.needsAttention(
                notifAccessMissing = true,
                accessibilityMissing = true,
                contactsPermissionMissing = true,
            ),
        )
    }

    @Test
    fun `needsAttention flags Navigation and Search when accessibility or contacts permission is missing`() {
        assertTrue(
            SettingsCategory.NAVIGATION_AND_SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = true,
                contactsPermissionMissing = false,
            ),
        )
        assertTrue(
            SettingsCategory.NAVIGATION_AND_SEARCH.needsAttention(
                notifAccessMissing = false,
                accessibilityMissing = false,
                contactsPermissionMissing = true,
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary returns Off when none enabled`() {
        assertEquals(
            "Off",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = false,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }

    @Test
    fun `formatInlineNotificationsSummary joins enabled surfaces in order`() {
        assertEquals(
            "Folders",
            formatInlineNotificationsSummary(
                favorites = false,
                folders = true,
                appList = false,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
        assertEquals(
            "Favorites, Folders, App list",
            formatInlineNotificationsSummary(
                favorites = true,
                folders = true,
                appList = true,
                favoritesLabel = "Favorites",
                foldersLabel = "Folders",
                appListLabel = "App list",
                offLabel = "Off",
            ),
        )
    }
}
