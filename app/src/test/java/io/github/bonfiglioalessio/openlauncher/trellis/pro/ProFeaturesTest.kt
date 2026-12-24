package io.github.bonfiglioalessio.openlauncher.trellis.pro

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProFeaturesTest {
    @Test fun profiles() {
        assertTrue(ProFeatures.canCreateProfile(false, 0))
        assertTrue(ProFeatures.canCreateProfile(false, 1))
        assertFalse(ProFeatures.canCreateProfile(false, 2))
        assertFalse(ProFeatures.canCreateProfile(false, 5))
        assertTrue(ProFeatures.canCreateProfile(true, 0))
        assertTrue(ProFeatures.canCreateProfile(true, 99))
    }
    @Test fun gates() {
        // Trellis additions only: automated triggers and full digest history.
        assertFalse(ProFeatures.canUseAutomatedTriggers(false))
        assertTrue(ProFeatures.canUseAutomatedTriggers(true))
        assertFalse(ProFeatures.canUseFullNotificationDigest(false))
        assertTrue(ProFeatures.canUseFullNotificationDigest(true))
    }
    @Test fun agentsAndWorkMappingAreFree() {
        assertTrue(ProFeatures.canUseAgents(false))
        assertTrue(ProFeatures.canUseWorkProfileMapping(false))
    }
    @Test fun digestVisibility() {
        assertEquals((1..5).toList(), ProFeatures.visibleDigestItems(false, (1..10).toList()))
        assertEquals((1..10).toList(), ProFeatures.visibleDigestItems(true, (1..10).toList()))
        assertEquals((1..3).toList(), ProFeatures.visibleDigestItems(false, (1..3).toList()))
        assertEquals((1..3).toList(), ProFeatures.visibleDigestItems(true, (1..3).toList()))
        assertEquals(emptyList<Int>(), ProFeatures.visibleDigestItems<Int>(false, emptyList()))
        assertEquals(listOf(1, 2), ProFeatures.visibleDigestItems(false, (1..10).toList(), limit = 2))
        assertEquals(5, ProFeatures.FREE_DIGEST_HISTORY_LIMIT)
    }
    @Test fun constantsAndEffectivePro() {
        assertEquals("pro_lifetime_unlock", ProFeatures.PRO_PRODUCT_ID)
        assertEquals(2, ProFeatures.MAX_FREE_PROFILES)
        assertFalse(ProFeatures.isProUnlocked(false, false))
        assertTrue(ProFeatures.isProUnlocked(true, false))
        assertTrue(ProFeatures.isProUnlocked(false, true))
        assertTrue(ProFeatures.isProUnlocked(true, true))
    }
}