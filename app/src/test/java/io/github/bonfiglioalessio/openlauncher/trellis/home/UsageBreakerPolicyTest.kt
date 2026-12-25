package io.github.bonfiglioalessio.openlauncher.trellis.home

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UsageBreakerPolicyTest {
    private val rule = UsageBreakerPolicy.Rule("com.example", limitMinutes = 30, cooldownMinutes = 60)

    @Test fun `reminds at limit`() =
        assertTrue(UsageBreakerPolicy.shouldRemind(true, rule, 30, 0L, 1_000L))

    @Test fun `no remind below limit`() =
        assertFalse(UsageBreakerPolicy.shouldRemind(true, rule, 29, 0L, 1_000L))

    @Test fun `cooldown suppresses repeat`() =
        assertFalse(UsageBreakerPolicy.shouldRemind(true, rule, 45, 1_000L, 1_000L + 30 * 60_000L))

    @Test fun `disabled or no rule never reminds`() {
        assertFalse(UsageBreakerPolicy.shouldRemind(false, rule, 99, 0L, 1L))
        assertFalse(UsageBreakerPolicy.shouldRemind(true, null, 99, 0L, 1L))
    }
}
