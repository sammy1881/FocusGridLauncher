package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** Layer 2: MCP tool exposure — JSON-schema primitives over launcher capabilities. */
data class McpTool(
    val name: String,
    val description: String,
    val inputSchemaJson: String,
    val destructive: Boolean = false,
    val requiresHumanApproval: Boolean = destructive,
)

object McpToolCatalog {
    val tools: List<McpTool> = listOf(
        McpTool("query_installed_packages", "List installed apps (package, label, user serial).", """{"type":"object","properties":{"query":{"type":"string"}}}"""),
        McpTool("read_notification_summary", "Summarize active notifications via NotificationListenerService.", """{"type":"object","properties":{"package":{"type":"string"}}}"""),
        McpTool("read_calendar", "Read upcoming calendar events.", """{"type":"object","properties":{"hours":{"type":"integer"}}}"""),
        McpTool("set_dnd", "Turn Do Not Disturb on or off.", """{"type":"object","properties":{"enabled":{"type":"boolean"}},"required":["enabled"]}""", destructive = true),
        McpTool("launch_app", "Launch an app by package + user serial.", """{"type":"object","properties":{"package":{"type":"string"},"userSerial":{"type":"integer"}},"required":["package"]}"""),
        McpTool("hide_app", "Hide an app from the drawer.", """{"type":"object","properties":{"appKey":{"type":"string"}},"required":["appKey"]}""", destructive = true),
        McpTool("pin_widget", "Pin a widget to Home.", """{"type":"object","properties":{"appWidgetId":{"type":"integer"}},"required":["appWidgetId"]}""", destructive = true),
        McpTool("apply_theme", "Apply a built-in theme by id.", """{"type":"object","properties":{"themeId":{"type":"string"}},"required":["themeId"]}"""),
        McpTool("send_message", "Send a message (human approval required).", """{"type":"object","properties":{"contact":{"type":"string"},"text":{"type":"string"}},"required":["contact","text"]}""", destructive = true),
    )

    fun destructiveTools(): List<McpTool> = tools.filter { it.destructive }
    fun find(name: String): McpTool? = tools.firstOrNull { it.name == name }
}
