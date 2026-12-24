package io.github.bonfiglioalessio.openlauncher.trellis.home

object PopupContentPolicy {
    fun showNotifications(eligible: Boolean, hasAccess: Boolean): Boolean = eligible && hasAccess
    fun showShortcuts(shortcutCount: Int): Boolean = shortcutCount > 0
}
