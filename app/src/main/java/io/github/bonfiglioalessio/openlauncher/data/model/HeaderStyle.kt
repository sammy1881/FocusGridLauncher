package io.github.bonfiglioalessio.openlauncher.data.model

/**
 * Header style for the clock/date header area on Home: [STANDARD] keeps the usual
 * spacing between header elements; [COMPACT] tightens the shared top slot so more
 * of the screen goes to apps. Persisted via [io.github.bonfiglioalessio.openlauncher.data.repository.PrefsRepository]
 * and backed up like other Home preferences.
 */
enum class HeaderStyle(val id: String) {
    STANDARD("standard"),
    COMPACT("compact");

    companion object {
        fun fromId(id: String?): HeaderStyle = entries.firstOrNull { it.id == id } ?: STANDARD
    }
}
