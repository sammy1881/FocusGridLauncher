package io.github.bonfiglioalessio.openlauncher.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class HeaderStyleTest {
    @Test
    fun `fromId round-trips and defaults unknown values to standard`() {
        assertEquals(HeaderStyle.STANDARD, HeaderStyle.fromId("standard"))
        assertEquals(HeaderStyle.COMPACT, HeaderStyle.fromId("compact"))
        assertEquals(HeaderStyle.STANDARD, HeaderStyle.fromId(null))
        assertEquals(HeaderStyle.STANDARD, HeaderStyle.fromId("bogus"))
    }
}
