package nl.klrnbk.daan.appiecal.apps.schedule.util

import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class AhTimeTest {
    @Test
    fun `reads AH's local times in winter and summer`() {
        assertEquals(Instant.parse("2026-12-14T07:00:00Z"), parseAh("2026-12-14T08:00:00"))
        assertEquals(Instant.parse("2026-07-14T06:00:00Z"), parseAh("2026-07-14T08:00:00"))
    }

    @Test
    fun `writes an instant as AH's local time`() {
        assertEquals("2026-07-14T08:00:00", Instant.parse("2026-07-14T06:00:00Z").toAhString())
    }
}
