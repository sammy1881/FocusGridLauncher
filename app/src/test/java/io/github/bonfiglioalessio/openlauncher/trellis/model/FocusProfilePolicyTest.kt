package io.github.bonfiglioalessio.openlauncher.trellis.model

import io.github.bonfiglioalessio.openlauncher.data.model.FocusProfileEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusProfilePolicyTest {

    @Test
    fun `sanitizeAccentHex accepts valid hex and rejects everything else`() {
        assertEquals("#FFB300", FocusProfilePolicy.sanitizeAccentHex("#FFB300"))
        assertEquals("#3B82F6", FocusProfilePolicy.sanitizeAccentHex("#3b82f6"))
        assertEquals("#ABCDEF", FocusProfilePolicy.sanitizeAccentHex("  #ABCDEF  "))
        assertNull(FocusProfilePolicy.sanitizeAccentHex(null))
        assertNull(FocusProfilePolicy.sanitizeAccentHex(""))
        assertNull(FocusProfilePolicy.sanitizeAccentHex("#FFB30"))
        assertNull(FocusProfilePolicy.sanitizeAccentHex("#FFB3000"))
        assertNull(FocusProfilePolicy.sanitizeAccentHex("FFB300"))
        assertNull(FocusProfilePolicy.sanitizeAccentHex("rgb(255,179,0)"))
    }

    @Test
    fun `clampDimAmount stays within zero to one`() {
        assertEquals(0.25f, FocusProfilePolicy.clampDimAmount(0.25f), 0.001f)
        assertEquals(0f, FocusProfilePolicy.clampDimAmount(-1f), 0.001f)
        assertEquals(1f, FocusProfilePolicy.clampDimAmount(2f), 0.001f)
        assertEquals(0.5f, FocusProfilePolicy.clampDimAmount(0.5f), 0.001f)
    }

    @Test
    fun `isValidAppKey accepts package and serial forms`() {
        assertTrue(FocusProfilePolicy.isValidAppKey("com.android.settings|0"))
        assertTrue(FocusProfilePolicy.isValidAppKey("com.whatsapp|10"))
        assertTrue(FocusProfilePolicy.isValidAppKey("com.example.app|"))
        assertFalse(FocusProfilePolicy.isValidAppKey(""))
        assertFalse(FocusProfilePolicy.isValidAppKey("com.example.app"))
        assertFalse(FocusProfilePolicy.isValidAppKey("|0"))
        assertFalse(FocusProfilePolicy.isValidAppKey("com.example.app|abc"))
    }

    @Test
    fun `applyHiddenOverrides removes hidden apps and keeps the rest`() {
        val keys = listOf("com.a|0", "com.b|0", "com.c|10")
        val overrides = listOf(
            FocusProfileAppOverride(appKey = "com.b|0", isHidden = true),
            FocusProfileAppOverride(appKey = "com.c|10", isHidden = false),
        )
        assertEquals(listOf("com.a|0", "com.c|10"), FocusProfilePolicy.applyHiddenOverrides(keys, overrides))
    }

    @Test
    fun `applyHiddenOverrides with no overrides is a passthrough`() {
        val keys = listOf("com.a|0", "com.b|0")
        assertEquals(keys, FocusProfilePolicy.applyHiddenOverrides(keys, emptyList()))
    }

    @Test
    fun `pinnedAppKeys returns only pinned keys`() {
        val overrides = listOf(
            FocusProfileAppOverride(appKey = "com.a|0", isPinned = true),
            FocusProfileAppOverride(appKey = "com.b|0", isPinned = false),
            FocusProfileAppOverride(appKey = "com.c|10", isPinned = null),
        )
        assertEquals(setOf("com.a|0"), FocusProfilePolicy.pinnedAppKeys(overrides))
    }

    @Test
    fun `applyPinnedOrder puts pinned apps first`() {
        val keys = listOf("com.a|0", "com.b|0", "com.c|10", "com.d|0")
        val overrides = listOf(
            FocusProfileAppOverride(appKey = "com.c|10", isPinned = true),
            FocusProfileAppOverride(appKey = "com.d|0", isPinned = true),
        )
        assertEquals(
            listOf("com.c|10", "com.d|0", "com.a|0", "com.b|0"),
            FocusProfilePolicy.applyPinnedOrder(keys, overrides),
        )
    }

    @Test
    fun `applyPinnedOrder with no pins is a passthrough`() {
        val keys = listOf("com.a|0", "com.b|0")
        assertEquals(keys, FocusProfilePolicy.applyPinnedOrder(keys, emptyList()))
    }

    @Test
    fun `resolveActiveProfile picks active id and falls back to first on null stale or unknown profiles`() {
        val personal = FocusProfileEntity(id = 1, name = "Personal", orderIndex = 0)
        val work = FocusProfileEntity(id = 2, name = "Work", orderIndex = 1)
        val gaming = FocusProfileEntity(id = 3, name = "Gaming", orderIndex = 2)
        val profiles = listOf(work, gaming, personal)

        assertEquals(work, FocusProfilePolicy.resolveActiveProfile(profiles, activeId = 2, isPro = false))
        assertEquals(personal, FocusProfilePolicy.resolveActiveProfile(profiles, activeId = null, isPro = false))
        assertEquals(personal, FocusProfilePolicy.resolveActiveProfile(profiles, activeId = 999, isPro = true))
        assertNull(FocusProfilePolicy.resolveActiveProfile(emptyList(), activeId = 1, isPro = true))
    }

    @Test
    fun `resolveActiveProfile downgrades a Pro-only active profile to the first free profile`() {
        val profiles = listOf(
            FocusProfileEntity(id = 10, name = "Gaming", orderIndex = 5),
            FocusProfileEntity(id = 11, name = "Personal", orderIndex = 1),
            FocusProfileEntity(id = 12, name = "Work", orderIndex = 2),
        )

        assertEquals(
            profiles[1],
            FocusProfilePolicy.resolveActiveProfile(profiles, activeId = 10, isPro = false),
        )
        assertEquals(
            profiles[0],
            FocusProfilePolicy.resolveActiveProfile(profiles, activeId = 10, isPro = true),
        )
    }

    @Test
    fun `resolveSwipeUpAction returns the override uri or null`() {
        val overrides = listOf(
            FocusProfileAppOverride(appKey = "com.a|0", swipeUpActionUri = "component:com.a/.Main"),
        )
        assertEquals("component:com.a/.Main", FocusProfilePolicy.resolveSwipeUpAction("com.a|0", overrides))
        assertNull(FocusProfilePolicy.resolveSwipeUpAction("com.b|0", overrides))
        assertNull(FocusProfilePolicy.resolveSwipeUpAction("com.a|0", emptyList()))
    }
}