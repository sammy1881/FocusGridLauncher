package io.github.bonfiglioalessio.openlauncher.trellis.agenda

import org.junit.Assert.assertEquals
import org.junit.Test

class AgendaHeaderStateTest {
    @Test
    fun `loading wins over all other states`() {
        assertEquals(
            AgendaHeaderState.Loading,
            resolveAgendaHeaderState(isLoading = true, permissionGranted = false, upcomingLabel = "Standup"),
        )
    }

    @Test
    fun `permission required when calendar access is missing`() {
        assertEquals(
            AgendaHeaderState.PermissionRequired,
            resolveAgendaHeaderState(isLoading = false, permissionGranted = false, upcomingLabel = null),
        )
    }

    @Test
    fun `empty when granted but no upcoming item`() {
        assertEquals(
            AgendaHeaderState.Empty,
            resolveAgendaHeaderState(isLoading = false, permissionGranted = true, upcomingLabel = null),
        )
    }

    @Test
    fun `upcoming when granted and an item exists`() {
        assertEquals(
            AgendaHeaderState.Upcoming("Standup"),
            resolveAgendaHeaderState(isLoading = false, permissionGranted = true, upcomingLabel = "Standup"),
        )
    }
}
