package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertContains

class IcalServiceTest {
    @Test
    fun `writes a UTC event with the event id as UID`() {
        val ics =
            IcalService()
                .createEvent(
                    "shift-1",
                    "Shift",
                    "Operatie",
                    "Soendaplein",
                    ZonedDateTime.parse("2025-07-28T14:00:00+02:00[Europe/Brussels]"),
                    ZonedDateTime.parse("2025-07-28T20:00:00+02:00[Europe/Brussels]"),
                ).toString()

        assertContains(ics, "UID:shift-1")
        assertContains(ics, "DTSTAMP:") // required by RFC 5545; strict servers reject events without it
        assertContains(ics, "SUMMARY:Shift")
        assertContains(ics, "DTSTART:20250728T120000Z")
        assertContains(ics, "DTEND:20250728T180000Z")
        assertContains(ics, "LOCATION:Soendaplein")
    }
}
