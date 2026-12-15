package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

class CalendarProvidersTest {
    private val caldav =
        object : CalendarProvider {
            override val type = "caldav"

            override fun discover(request: nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest) = TODO()

            override fun listCalendars(account: LinkedAccount) = TODO()

            override fun calendarLocation(account: LinkedAccount, href: String) = TODO()

            override fun calendarHref(location: String) = TODO()

            override fun putEvent(account: LinkedAccount, event: nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest) = TODO()

            override fun deleteEvent(account: LinkedAccount, eventId: String) = TODO()
        }
    private val providers = CalendarProviders(listOf(caldav))

    @Test
    fun `finds a provider by type and rejects an unknown one`() {
        assertSame(caldav, providers.get("caldav"))
        val e = assertFailsWith<ResponseStatusException> { providers.get("google") }
        assertEquals(HttpStatus.BAD_REQUEST, e.statusCode)
    }
}
