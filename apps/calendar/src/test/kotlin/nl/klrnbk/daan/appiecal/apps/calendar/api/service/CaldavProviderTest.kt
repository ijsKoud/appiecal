package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.CaldavClient
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class CaldavProviderTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val provider = CaldavProvider(CaldavClient(builder, UrlGuard(CalendarProperties("", caldavAllowPrivate = true))), IcalService())

    private fun account(calendarUrl: String? = "https://dav.example.test/cals/work/") =
        LinkedAccount("caldav", "Basic", "abc", "https://dav.example.test/cals/", calendarUrl)

    private fun event(id: String) =
        CreateEventRequest(id, "Shift", "d", "l", ZonedDateTime.parse("2025-07-28T12:00:00Z"), ZonedDateTime.parse("2025-07-28T18:00:00Z"))

    @Test
    fun `writes the event as an ics file in the selected calendar`() {
        server
            .expect(requestTo("https://dav.example.test/cals/work/e1.ics"))
            .andExpect(method(org.springframework.http.HttpMethod.PUT))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("UID:e1")))
            .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.TEXT_PLAIN))

        provider.putEvent(account(), event("e1"))
        server.verify()
    }

    @Test
    fun `needs a selected calendar and a safe event id`() {
        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ResponseStatusException> { provider.putEvent(account(null), event("e1")) }.statusCode)
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException> { provider.deleteEvent(account(), "../x") }.statusCode)
    }
}
