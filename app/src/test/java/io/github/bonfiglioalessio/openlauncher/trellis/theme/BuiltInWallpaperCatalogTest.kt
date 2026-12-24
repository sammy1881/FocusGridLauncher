package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class BuiltInWallpaperCatalogTest {
    @Test fun `catalog has light and dark originals with attribution`() {
        assertTrue(BuiltInWallpaperCatalog.entries.size >= 4)
        assertTrue(BuiltInWallpaperCatalog.entries.any { it.isLight })
        assertTrue(BuiltInWallpaperCatalog.entries.any { !it.isLight })
        assertTrue(BuiltInWallpaperCatalog.entries.all { it.license.isNotBlank() && it.author.isNotBlank() })
    }
    @Test fun `selection state rejects unknown ids and keeps previous on failure`() {
        assertEquals(WallpaperSelectionState.Unselected, WallpaperSelectionState.select("nope"))
        assertEquals(WallpaperSelectionState.Selected("dawn"), WallpaperSelectionState.select("dawn"))
        assertEquals(WallpaperSelectionState.ApplyFailed("dusk", "dawn"), WallpaperSelectionState.applyFailed("dusk", "dawn"))
    }
}
