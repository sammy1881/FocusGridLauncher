package io.github.bonfiglioalessio.openlauncher.service

import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestIntakePolicy
import io.github.bonfiglioalessio.openlauncher.trellis.notification.DigestNotificationDescriptor
import io.github.bonfiglioalessio.openlauncher.trellis.notification.NotificationFilterPolicy
import io.github.bonfiglioalessio.openlauncher.trellis.pro.ProFeatures
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FocusDigestListenerLogicTest {
    @Test
    fun `listener filters only when the active profile opts in`() {
        assertTrue(NotificationFilterPolicy.shouldFilter(true, false, false, false, false, null))
        assertFalse(NotificationFilterPolicy.shouldFilter(false, false, false, false, false, null))
    }

    @Test
    fun `listener intake covers filtering off missing access exempt categories and agent sources`() {
        val ordinary = DigestNotificationDescriptor("key", "pkg")
        assertFalse(DigestIntakePolicy.decide(true, false, ordinary).eligible)
        assertFalse(DigestIntakePolicy.decide(false, true, ordinary).eligible)
        assertFalse(DigestIntakePolicy.decide(true, true, ordinary.copy(category = "alarm")).eligible)
        assertFalse(DigestIntakePolicy.decide(true, true, ordinary.copy(isOngoing = true)).eligible)
        assertFalse(DigestIntakePolicy.decide(true, true, ordinary, isAgentSource = true).eligible)
        assertTrue(DigestIntakePolicy.decide(true, true, ordinary).eligible)
    }

    @Test
    fun `listener cancels only after a successful insert`() {
        val decision = DigestIntakePolicy.decide(true, true, DigestNotificationDescriptor("key", "pkg"))
        assertTrue(DigestIntakePolicy.shouldCancelAfterStore(decision, insertSucceeded = true))
        assertFalse(DigestIntakePolicy.shouldCancelAfterStore(decision, insertSucceeded = false))
    }

    @Test
    fun `listener repeated posts deduplicate and scan skips stored keys`() {
        val repeated = listOf(
            DigestNotificationDescriptor("same", "pkg"),
            DigestNotificationDescriptor("same", "pkg"),
            DigestNotificationDescriptor("stored", "pkg"),
        )
        val picked = DigestIntakePolicy.scanCandidates(
            notifications = repeated,
            hasAccess = true,
            profileFilteringEnabled = true,
            existingKeys = setOf("stored"),
        )
        assertEquals(1, picked.size)
    }

    @Test
    fun `free users see latest five digest entries and pro sees all`() {
        val entries = (1..8).toList()
        assertEquals((1..5).toList(), ProFeatures.visibleDigestItems(isPro = false, entries))
        assertEquals(entries, ProFeatures.visibleDigestItems(isPro = true, entries))
    }
}
