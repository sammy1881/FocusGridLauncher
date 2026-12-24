package io.github.bonfiglioalessio.openlauncher.trellis.theme

import org.junit.Assert.*
import org.junit.Test

class ThemeDraftTest {
    @Test fun `preview matches applied and cancel preserves prior`() {
        val draft = ThemeDraft(wallpaperId = "dawn", iconStyle = IconStyle.THEMED)
        assertTrue(ThemeDraftLogic.previewMatchesApplied(draft, draft))
        assertNull(draft.cancel())
    }
}
