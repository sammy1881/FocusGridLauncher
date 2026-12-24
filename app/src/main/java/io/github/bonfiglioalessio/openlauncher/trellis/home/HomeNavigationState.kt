package io.github.bonfiglioalessio.openlauncher.trellis.home

/** Pure navigation state for Home search return: scroll is preserved, search clears. */
object HomeNavigationState {
    fun returnFromSearch(currentScrollIndex: Int, currentScrollOffset: Int): Pair<Int, Int> =
        currentScrollIndex.coerceAtLeast(0) to currentScrollOffset.coerceAtLeast(0)

    fun shouldShowSearchButton(dockHasSearch: Boolean, bottomBarHasSearch: Boolean): Boolean =
        !dockHasSearch && !bottomBarHasSearch
}
