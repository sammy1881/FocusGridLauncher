package io.github.bonfiglioalessio.openlauncher.trellis.agents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandRouterTest {
    @Test fun `prefix routes to provider`() {
        assertEquals(CommandRoute.Agent("gemini", "draft a message"), CommandRouter.route("@gemini draft a message"))
        assertEquals(CommandRoute.Agent("openai", "summarize"), CommandRouter.route("@gpt summarize"))
        assertEquals(CommandRoute.Local("hello"), CommandRouter.route("@local hello"))
    }

    @Test fun `fast path toggles`() {
        assertTrue(CommandRouter.route("wifi on") is CommandRoute.FastPath)
        assertTrue(CommandRouter.route("dnd off") is CommandRoute.FastPath)
        assertEquals("android.intent.action.CALL", (CommandRouter.route("call Richa") as CommandRoute.FastPath).action)
    }

    @Test fun `open installed app is fast path`() {
        assertTrue(CommandRouter.route("open Chrome", setOf("Chrome")) is CommandRoute.FastPath)
        assertTrue(CommandRouter.route("open Chrome") is CommandRoute.Local)
    }

    @Test fun `multi-step goes to agent`() {
        assertTrue(CommandRouter.route("draft a message to Richa and mute notifications for an hour") is CommandRoute.Agent)
    }

    @Test fun `short query goes local`() {
        assertTrue(CommandRouter.route("hello") is CommandRoute.Local)
    }
}
