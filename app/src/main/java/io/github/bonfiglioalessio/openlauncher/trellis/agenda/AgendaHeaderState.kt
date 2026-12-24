package io.github.bonfiglioalessio.openlauncher.trellis.agenda

/**
 * Compact agenda-header states for Home. Pure derivation (unit tested on the JVM):
 * the UI renders one of these instead of branching on permission/event data.
 */
sealed interface AgendaHeaderState {
    /** Calendar data not yet loaded; show a placeholder. */
    data object Loading : AgendaHeaderState

    /** Calendar permission not granted; show an Allow action. */
    data object PermissionRequired : AgendaHeaderState

    /** Permission granted but no upcoming event/task. */
    data object Empty : AgendaHeaderState

    /** An upcoming item exists; [label] is pre-formatted by the caller. */
    data class Upcoming(val label: String) : AgendaHeaderState
}

fun resolveAgendaHeaderState(
    isLoading: Boolean,
    permissionGranted: Boolean,
    upcomingLabel: String?,
): AgendaHeaderState = when {
    isLoading -> AgendaHeaderState.Loading
    !permissionGranted -> AgendaHeaderState.PermissionRequired
    upcomingLabel == null -> AgendaHeaderState.Empty
    else -> AgendaHeaderState.Upcoming(upcomingLabel)
}
