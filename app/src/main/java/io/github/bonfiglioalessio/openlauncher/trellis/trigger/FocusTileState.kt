package io.github.bonfiglioalessio.openlauncher.trellis.trigger

/** Pure Quick Settings tile logic (unit tested on the JVM). */
object FocusTileState {
    const val MAX_LABEL_LENGTH = 14

    /** Id of the next allowed profile after [currentId], wrapping around. */
    fun nextProfileId(allowedIds: List<Int>, currentId: Int?): Int? {
        if (allowedIds.isEmpty()) return null
        val index = allowedIds.indexOfFirst { it == currentId }
        return allowedIds[(index + 1) % allowedIds.size]
    }

    /** Tile label truncated to the platform-friendly maximum. */
    fun labelFor(name: String): String = name.take(MAX_LABEL_LENGTH)

    /** Allowed profiles: all when Pro, otherwise only the first [freeLimit]. */
    fun allowedIds(allIds: List<Int>, isPro: Boolean, freeLimit: Int): List<Int> =
        if (isPro) allIds else allIds.take(freeLimit.coerceAtLeast(0))
}
