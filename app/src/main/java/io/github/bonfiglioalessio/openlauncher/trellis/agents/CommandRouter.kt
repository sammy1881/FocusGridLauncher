package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** Layer 1: unified command & intent router. Fast-path intents first, agentic fallback. */
sealed interface CommandRoute {
    /** Deterministic Android Intent — zero LLM latency. */
    data class FastPath(val action: String, val target: String, val extras: Map<String, String> = emptyMap()) : CommandRoute
    /** Natural language / multi-step — hand to the active agent orchestrator. */
    data class Agent(val provider: String, val query: String) : CommandRoute
    /** On-device local router decides local vs cloud escalation. */
    data class Local(val query: String) : CommandRoute
}

object CommandRouter {
    private val prefixes = mapOf(
        "@gemini" to "gemini", "@gpt" to "openai", "@openai" to "openai",
        "@openrouter" to "openrouter", "@anthropic" to "anthropic", "@local" to "local",
    )

    fun route(query: String, installedApps: Set<String> = emptySet()): CommandRoute {
        val q = query.trim()
        if (q.isEmpty()) return CommandRoute.Local("")
        prefixes.entries.firstOrNull { (p, _) -> q.startsWith(p, ignoreCase = true) }?.let { (_, provider) ->
            val rest = q.substringAfter(' ').trim()
            return if (provider == "local") CommandRoute.Local(rest) else CommandRoute.Agent(provider, rest)
        }
        // Fast-path: system toggles
        when {
            q.equals("wifi on", true) || q.equals("turn wifi on", true) -> return CommandRoute.FastPath("toggle_wifi", "on")
            q.equals("wifi off", true) || q.equals("turn wifi off", true) -> return CommandRoute.FastPath("toggle_wifi", "off")
            q.equals("bluetooth on", true) -> return CommandRoute.FastPath("toggle_bluetooth", "on")
            q.equals("bluetooth off", true) -> return CommandRoute.FastPath("toggle_bluetooth", "off")
            q.equals("dnd on", true) || q.equals("do not disturb on", true) -> return CommandRoute.FastPath("set_dnd", "on")
            q.equals("dnd off", true) || q.equals("do not disturb off", true) -> return CommandRoute.FastPath("set_dnd", "off")
            q.equals("torch on", true) -> return CommandRoute.FastPath("toggle_torch", "on")
            q.equals("torch off", true) -> return CommandRoute.FastPath("toggle_torch", "off")
            q.startsWith("open ", true) && q.removePrefix("open ").trim().let { it in installedApps } ->
                return CommandRoute.FastPath("android.intent.action.MAIN", q.removePrefix("open ").trim())
            q.startsWith("call ", true) -> return CommandRoute.FastPath("android.intent.action.CALL", q.removePrefix("call ").trim())
            q.startsWith("search ", true) -> return CommandRoute.FastPath("web_search", q.removePrefix("search ").trim())
        }
        // Multi-step / natural language -> agent; short single-word -> local router.
        return if (q.contains(" and ") || q.contains(" then ") || q.split(' ').size > 6) {
            CommandRoute.Agent("default", q)
        } else {
            CommandRoute.Local(q)
        }
    }
}
