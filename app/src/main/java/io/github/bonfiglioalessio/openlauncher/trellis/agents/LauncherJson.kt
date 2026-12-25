package io.github.bonfiglioalessio.openlauncher.trellis.agents

/** Declarative launcher.json — agents read/mutate layout without code changes. */
data class LauncherJson(
    val version: Int = 1,
    val homeLayoutMode: String = "LIST",
    val themeId: String? = null,
    val pinnedWidgetIds: List<Int> = emptyList(),
    val hiddenAppKeys: List<String> = emptyList(),
    val showAgentsOnHome: Boolean = true,
) {
    fun toJson(): String = buildString {
        append("{\"version\":$version,\"homeLayoutMode\":\"$homeLayoutMode\"")
        themeId?.let { append(",\"themeId\":\"$it\"") }
        append(",\"pinnedWidgetIds\":[${pinnedWidgetIds.joinToString()}]")
        append(",\"hiddenAppKeys\":[${hiddenAppKeys.joinToString { "\"$it\"" }}]")
        append(",\"showAgentsOnHome\":$showAgentsOnHome}")
    }

    companion object {
        fun parse(json: String): LauncherJson? = runCatching {
            fun str(key: String): String? =
                Regex("\"$key\"\\s*:\\s*\"([^\"]*)\"").find(json)?.groupValues?.get(1)
            fun bool(key: String, default: Boolean): Boolean =
                Regex("\"$key\"\\s*:\\s*(true|false)").find(json)?.groupValues?.get(1)?.toBoolean() ?: default
            fun ints(key: String): List<Int> =
                Regex("\"$key\"\\s*:\\s*\\[([^\\]]*)\\]").find(json)?.groupValues?.get(1)
                    ?.split(',')?.mapNotNull { it.trim().toIntOrNull() } ?: emptyList()
            fun strs(key: String): List<String> =
                Regex("\"$key\"\\s*:\\s*\\[([^\\]]*)\\]")?.let { re ->
                    re.find(json)?.groupValues?.get(1)?.let { inner ->
                        Regex("\"([^\"]*)\"").findAll(inner).map { it.groupValues[1] }.toList()
                    }
                } ?: emptyList()
            val version = Regex("\"version\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.get(1)?.toIntOrNull() ?: 1
            LauncherJson(
                version = version,
                homeLayoutMode = str("homeLayoutMode") ?: "LIST",
                themeId = str("themeId"),
                pinnedWidgetIds = ints("pinnedWidgetIds"),
                hiddenAppKeys = strs("hiddenAppKeys"),
                showAgentsOnHome = bool("showAgentsOnHome", true),
            )
        }.getOrNull()
    }
}
