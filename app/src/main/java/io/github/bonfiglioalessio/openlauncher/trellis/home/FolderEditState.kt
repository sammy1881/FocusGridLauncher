package io.github.bonfiglioalessio.openlauncher.trellis.home

data class FolderEditState(val name: String = "", val appKeys: List<String> = emptyList(), val colorHex: String = "#3B82F6") {
    val canSave: Boolean get() = name.isNotBlank() && appKeys.isNotEmpty()
    fun add(appKey: String): FolderEditState = if (appKey in appKeys) this else copy(appKeys = appKeys + appKey)
    fun remove(appKey: String): FolderEditState = copy(appKeys = appKeys - appKey)
    fun move(from: Int, to: Int): FolderEditState {
        if (from !in appKeys.indices || to !in appKeys.indices || from == to) return this
        val next = appKeys.toMutableList().also { it.add(to, it.removeAt(from)) }
        return copy(appKeys = next)
    }
}
