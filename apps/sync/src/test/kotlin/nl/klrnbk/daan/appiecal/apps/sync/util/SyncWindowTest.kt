package nl.klrnbk.daan.appiecal.apps.sync.util

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncWindowTest {
    @Test
    fun `starts at Monday midnight in AH's zone and spans the given weeks`() {
        // Thursday 17 December 2026, 15:00 in Amsterdam.
        val (from, to) = syncWindow(Instant.parse("2026-12-17T14:00:00Z"), 4)

        assertEquals(Instant.parse("2026-12-13T23:00:00Z"), from) // Monday 14 December 00:00 CET
        assertEquals(Instant.parse("2027-01-10T23:00:00Z"), to) // Monday 11 January 00:00 CET
    }

    @Test
    fun `a Monday counts as its own week, and a clock change does not shift the end`() {
        // Monday 23 March 2026 00:30 CET; the clocks go forward on Sunday 29 March.
        val (from, to) = syncWindow(Instant.parse("2026-03-22T23:30:00Z"), 1)

        assertEquals(Instant.parse("2026-03-22T23:00:00Z"), from)
        assertEquals(Instant.parse("2026-03-29T22:00:00Z"), to) // Monday 30 March 00:00 CEST
    }
}
