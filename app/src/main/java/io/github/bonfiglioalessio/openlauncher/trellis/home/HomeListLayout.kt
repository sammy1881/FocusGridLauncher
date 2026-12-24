package io.github.bonfiglioalessio.openlauncher.trellis.home

object HomeListLayout {
    fun <T> favoritesFirst(favorites: List<T>, rest: List<T>): List<T> = favorites + rest.filterNot { it in favorites }
    fun sectionHeaderFor(index: Int, favoritesCount: Int): String? =
        when {
            index == 0 && favoritesCount > 0 -> "Favorites"
            index == favoritesCount && favoritesCount > 0 && favoritesCount < Int.MAX_VALUE -> "All apps"
            else -> null
        }
    fun isEmptySection(favoritesCount: Int, allCount: Int): Boolean = favoritesCount == 0 && allCount == 0
}
