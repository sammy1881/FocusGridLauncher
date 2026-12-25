package io.github.bonfiglioalessio.openlauncher.trellis.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationSummaryPolicyTest {
    private fun hold(
        enabled: Boolean = true,
        category: String? = "social",
        isOngoing: Boolean = false,
        isConversation: Boolean = false,
        excludeConversations: Boolean = false,
        includeSilent: Boolean = false,
        isSilent: Boolean = false,
        last: Long = 0L,
        now: Long = 60_000L,
    ) = NotificationSummaryPolicy.shouldHold(
        enabled, category, isOngoing, isConversation, excludeConversations, includeSilent, isSilent, last, now,
    )

    @Test fun `non-urgent held within interval`() = assertTrue(hold())

    @Test fun `urgent never held`() {
        assertFalse(hold(category = "call"))
        assertFalse(hold(isOngoing = true))
    }

    @Test fun `conversation excluded delivers immediately`() =
        assertFalse(hold(isConversation = true, excludeConversations = true))

    @Test fun `silent excluded unless included`() {
        assertFalse(hold(isSilent = true))
        assertTrue(hold(isSilent = true, includeSilent = true))
    }

    @Test fun `disabled never holds`() = assertFalse(hold(enabled = false))

    @Test fun `interval boundary releases`() =
        assertFalse(hold(last = 0L, now = NotificationSummaryPolicy.INTERVAL_MILLIS))

    @Test fun `next slot is six hours later`() =
        assertEquals(NotificationSummaryPolicy.INTERVAL_MILLIS, NotificationSummaryPolicy.nextSummaryAtMillis(0L))
}
