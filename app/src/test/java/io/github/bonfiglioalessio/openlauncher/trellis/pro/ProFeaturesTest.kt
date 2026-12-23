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
    @Test fun pins() {
        for (n in 0..5) assertTrue(ProFeatures.canPinMoreApps(false, n))
        assertFalse(ProFeatures.canPinMoreApps(false, 6))
        assertFalse(ProFeatures.canPinMoreApps(false, 7))
        assertTrue(ProFeatures.canPinMoreApps(true, 100))
    }
    @Test fun gates() {
        assertFalse(ProFeatures.canUseAutomatedTriggers(false))
        assertTrue(ProFeatures.canUseAutomatedTriggers(true))
        assertFalse(ProFeatures.canUseIconPacks(false))
        assertTrue(ProFeatures.canUseIconPacks(true))
        assertFalse(ProFeatures.canUseFullNotificationDigest(false))
        assertTrue(ProFeatures.canUseFullNotificationDigest(true))
        assertFalse(ProFeatures.canUseWidgets(false))
        assertTrue(ProFeatures.canUseWidgets(true))
        assertFalse(ProFeatures.canUseCustomIcons(false))
        assertTrue(ProFeatures.canUseCustomIcons(true))
        assertFalse(ProFeatures.canHideStatusBar(false))
        assertTrue(ProFeatures.canHideStatusBar(true))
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
        assertEquals(6, ProFeatures.MAX_FREE_PINNED_APPS)
        assertFalse(ProFeatures.isProUnlocked(false, false))
        assertTrue(ProFeatures.isProUnlocked(true, false))
        assertTrue(ProFeatures.isProUnlocked(false, true))
        assertTrue(ProFeatures.isProUnlocked(true, true))
    }
}
