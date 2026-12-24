package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.*
import org.junit.Test

class SuggestionRankingTest {
    @Test fun `pinned first then score, hidden excluded`() {
        val ranked = SuggestionRanking.rank(listOf(
            Suggestion("a|0", 9f), Suggestion("b|0", 1f, pinned = true), Suggestion("c|0", 8f, hidden = true)))
        assertEquals(listOf("b|0", "a|0"), ranked.map { it.appKey })
    }
    @Test fun `visibility needs usage access and visible items`() {
        assertFalse(SuggestionVisibility.visible(listOf(Suggestion("a|0", 1f)), usageAccessGranted = false))
        assertTrue(SuggestionVisibility.visible(listOf(Suggestion("a|0", 1f)), usageAccessGranted = true))
    }
}
