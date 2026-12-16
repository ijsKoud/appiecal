package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.api.models.store.StoreInformation
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.CalendarClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleActivity
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleShift
import org.mockito.Mockito.mock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private fun activity(
    description: String,
    start: String,
    end: String,
    code: String,
    paid: Boolean = true,
) = ScheduleActivity(description, Instant.parse(start), Instant.parse(end), code, paid)

class CalendarServiceTest {
    private val service = CalendarService(mock(CalendarClient::class.java))
    private val store = StoreInformation("1148", "Dorpsstraat", "Dorpsstraat 12a, 3511 AB Utrecht, Nederland")
    private val shift =
        ScheduleShift(
            "s1",
            "1148",
            Instant.parse("2026-12-14T07:00:00Z"),
            Instant.parse("2026-12-14T15:00:00Z"),
            listOf("OperatieGekoeld"),
            listOf(
                activity("Vers", "2026-12-14T07:00:00Z", "2026-12-14T11:00:00Z", "WRK"),
                activity("Pauze", "2026-12-14T11:00:00Z", "2026-12-14T11:30:00Z", "BRK", paid = false),
                activity("Kassa", "2026-12-14T11:30:00Z", "2026-12-14T15:00:00Z", "WRK"),
            ),
        )

    @Test
    fun `an event is named after the shift and holds the store, times in AH's zone and breaks`() {
        val event = service.event(shift, store)

        assertEquals("s1", event.eventId)
        assertEquals("Shift at Dorpsstraat (1148)", event.title)
        assertEquals(store.address, event.location)
        assertEquals(shift.startDate, event.startDate)
        assertTrue("Departments: Operatie gekoeld" in event.description)
        assertTrue("Amount of breaks: 1" in event.description)
        assertTrue("- Vers (08:00-12:00)" in event.description)
        assertTrue("- Kassa (12:30-16:00)" in event.description)
        assertTrue("- Meal break [UNPAID] (12:00-12:30)" in event.description)
    }

    @Test
    fun `without store details the event has a plain title and no location`() {
        val event = service.event(shift, null)

        assertEquals("Shift at store 1148", event.title)
        assertEquals("", event.location)
        assertFalse("Address:" in event.description)
    }

    @Test
    fun `only a shift that is nothing but absence is an absence day`() {
        val absence = shift.copy(activities = listOf(activity("Verlof", "2026-12-14T07:00:00Z", "2026-12-14T15:00:00Z", "ABSENCE AH")))

        assertTrue(service.isAbsenceDay(absence))
        assertFalse(service.isAbsenceDay(shift))
        assertFalse(service.isAbsenceDay(shift.copy(activities = emptyList())))
    }
}
