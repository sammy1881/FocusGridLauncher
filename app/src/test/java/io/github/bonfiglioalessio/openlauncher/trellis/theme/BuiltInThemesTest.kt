package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BuiltInThemesTest {
    @Test fun `at least 15 built-in themes`() {
        assertTrue("expected >15 themes, got ${BuiltInThemes.entries.size}", BuiltInThemes.entries.size > 15)
    }

    @Test fun `all wallpaper ids exist in catalog`() {
        BuiltInThemes.entries.forEach { theme ->
            assertNotNull("${theme.id} day wallpaper", BuiltInWallpaperCatalog.find(theme.dayWallpaperId))
            theme.nightWallpaperId?.let {
                assertNotNull("${theme.id} night wallpaper", BuiltInWallpaperCatalog.find(it))
            }
        }
    }

    @Test fun `theme ids are unique`() {
        assertEquals(BuiltInThemes.entries.size, BuiltInThemes.entries.map { it.id }.toSet().size)
    }

    @Test fun `dynamic theme resolves day and night wallpaper`() {
        val dynamic = BuiltInThemes.entries.first { it.isDynamic }
        assertEquals(dynamic.dayWallpaperId, dynamic.wallpaperIdForHour(12))
        assertEquals(dynamic.dayWallpaperId, dynamic.wallpaperIdForHour(6))
        assertEquals(dynamic.nightWallpaperId, dynamic.wallpaperIdForHour(21))
        assertEquals(dynamic.nightWallpaperId, dynamic.wallpaperIdForHour(3))
    }

    @Test fun `all themes are dynamic day and night`() {
        assertTrue(BuiltInThemes.entries.all { it.isDynamic })
    }

    @Test fun `icon styles cover more than four types`() {
        assertTrue(IconStyle.entries.size >= 8)
    }
}
