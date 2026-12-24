package io.github.bonfiglioalessio.openlauncher.trellis.home

sealed interface OnboardingState {
    data object NotStarted : OnboardingState
    data class ChoosingLayout(val skipped: Boolean = false) : OnboardingState
    data object Done : OnboardingState
    companion object {
        fun skip(): OnboardingState = Done
        fun choose(layoutId: String): OnboardingState = if (layoutId.isBlank()) ChoosingLayout() else Done
    }
}
