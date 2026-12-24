package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class SuggestionVisibilityTest {
    @Test fun `hidden suggestions stay hidden`() {
        assertFalse(SuggestionVisibility.visible(listOf(Suggestion("a|0", 1f, hidden = true)), true))
    }
}
