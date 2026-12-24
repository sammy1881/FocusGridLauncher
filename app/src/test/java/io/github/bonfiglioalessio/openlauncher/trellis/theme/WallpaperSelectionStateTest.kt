package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class WallpaperSelectionStateTest {
    @Test fun `blank selection is unselected`() {
        assertEquals(WallpaperSelectionState.Unselected, WallpaperSelectionState.select(null))
        assertEquals(WallpaperSelectionState.Unselected, WallpaperSelectionState.select("  "))
    }
}
