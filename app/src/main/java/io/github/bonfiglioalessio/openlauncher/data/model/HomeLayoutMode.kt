package io.github.bonfiglioalessio.openlauncher.data.model

/** How Home presents favorites, folders and shortcuts. */
enum class HomeLayoutMode(val id: String) {
    /** Classic OpenLauncher vertical rows. */
    LIST("list"),

    /** Tappable icon grid with compact labels. */
    ICON_GRID("icon_grid"),

    /** Prominent folder cards above the remaining shortcuts. */
    FOLDERS("folders");

    companion object {
        val DEFAULT: HomeLayoutMode = LIST
        const val MIN_GRID_COLUMNS = 3
        const val MAX_GRID_COLUMNS = 5
        const val DEFAULT_GRID_COLUMNS = 4

        fun fromId(id: String?): HomeLayoutMode =
            entries.firstOrNull { it.id == id?.trim() } ?: DEFAULT

        fun clampGridColumns(columns: Int): Int =
            columns.coerceIn(MIN_GRID_COLUMNS, MAX_GRID_COLUMNS)
    }
}
