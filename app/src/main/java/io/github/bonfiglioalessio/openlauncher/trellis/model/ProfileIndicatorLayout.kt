package io.github.bonfiglioalessio.openlauncher.trellis.model

/** I3: compact indicator layout decision — inline dots beside header, overflow selector beyond. */
object ProfileIndicatorLayout {
    const val MAX_INLINE = 4
    const val MIN_TOUCH_DP = 48

    fun visibleCount(profileCount: Int, availableWidthDp: Int): Int {
        if (profileCount <= 0) return 0
        val byWidth = (availableWidthDp / 44).coerceAtLeast(1)
        return minOf(profileCount, MAX_INLINE, byWidth)
    }

    fun showsOverflow(profileCount: Int, availableWidthDp: Int): Boolean =
        visibleCount(profileCount, availableWidthDp) < profileCount

    fun accessibilityName(profileName: String, selected: Boolean): String =
        if (selected) "$profileName, selected" else profileName
}
