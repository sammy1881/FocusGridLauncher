package io.github.bonfiglioalessio.openlauncher.trellis.home

object HomeGesturePolicy {
    fun stealsAppTap(swipeDeltaDp: Float): Boolean = swipeDeltaDp < 8f
    fun isUnavailable(actionId: String, supported: Set<String>): Boolean = actionId !in supported
}
