package io.github.bonfiglioalessio.openlauncher.data.model

/** Portable configuration for optional agent sources. Reply text and notification contents are never stored. */
data class AgentPrefs(
    val notificationSources: Set<String> = emptySet(),
    val companionEnabled: Boolean = false,
    val pinnedAgents: Set<String> = emptySet(),
    val hiddenAgents: Set<String> = emptySet(),
    val showAgentsOnHome: Boolean = true,
)

private val AGENT_SOURCE_PATTERN = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")

fun parseAgentSourceList(raw: String?): Set<String> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.length <= 255 && AGENT_SOURCE_PATTERN.matches(it) }
        .toCollection(LinkedHashSet())
}

fun serializeAgentSourceList(sources: Collection<String>): String =
    sources.mapNotNull { it.trim().takeIf { pkg -> pkg.length <= 255 && AGENT_SOURCE_PATTERN.matches(pkg) } }
        .distinct()
        .sorted()
        .joinToString("\n")

fun parseAgentKeyList(raw: String?): Set<String> {
    if (raw.isNullOrBlank()) return emptySet()
    return raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() && it.length <= 512 && '\n' !in it && '\r' !in it }
        .toCollection(LinkedHashSet())
}

fun serializeAgentKeyList(keys: Collection<String>): String =
    keys.mapNotNull { key ->
        key.trim().takeIf { it.isNotEmpty() && it.length <= 512 && '\n' !in it && '\r' !in it }
    }.distinct().sorted().joinToString("\n")
