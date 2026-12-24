package io.github.bonfiglioalessio.openlauncher.data.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupDigestExclusionTest {
    @Test
    fun `digest and trigger rows never export because they are Room tables not prefs`() {
        val names = BackupSetting.all.map { it.name }
        // Only the show_focus_digest toggle pref is backed up; digest rows and
        // context-trigger rows live in Room and are never part of a backup.
        assertEquals(listOf("show_focus_digest"), names.filter { it.contains("digest", ignoreCase = true) })
        assertFalse(names.any { it.contains("trigger", ignoreCase = true) })
        assertTrue(names.contains("show_focus_digest"))
    }
}
