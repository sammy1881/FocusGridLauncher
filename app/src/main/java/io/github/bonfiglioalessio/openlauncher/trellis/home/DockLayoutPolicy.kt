package io.github.bonfiglioalessio.openlauncher.trellis.home

object DockLayoutPolicy {
    const val MAX_DOCK_ACTIONS = 4
    fun dockActions(actions: List<String>): List<String> = actions.distinct().take(MAX_DOCK_ACTIONS)
    fun showEmptySlots(actions: List<String>, editMode: Boolean): Boolean = editMode && actions.size < MAX_DOCK_ACTIONS
}
