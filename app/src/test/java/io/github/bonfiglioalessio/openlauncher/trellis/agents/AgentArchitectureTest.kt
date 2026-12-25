package io.github.bonfiglioalessio.openlauncher.trellis.agents

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AgentArchitectureTest {
    @Test fun `mcp tools include destructive approval flags`() {
        assertTrue(McpToolCatalog.tools.size >= 8)
        assertTrue(McpToolCatalog.destructiveTools().all { it.requiresHumanApproval })
        assertEquals("send_message", McpToolCatalog.find("send_message")?.name)
    }

    @Test fun `local router escalates multi-step`() = runBlocking {
        assertEquals("escalate:cloud", LocalRouterBackend().complete("a and b").first())
        assertEquals("local:hello", LocalRouterBackend().complete("hello").first())
    }

    @Test fun `launcher json round trip`() {
        val original = LauncherJson(themeId = "aurora", pinnedWidgetIds = listOf(1, 2), hiddenAppKeys = listOf("com.x|0"))
        val parsed = LauncherJson.parse(original.toJson())
        assertEquals(original, parsed)
    }
}
