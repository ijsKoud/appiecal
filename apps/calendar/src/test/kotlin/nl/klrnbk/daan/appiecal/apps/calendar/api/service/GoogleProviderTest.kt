package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.GoogleCalendarClient
import org.hamcrest.Matchers.containsString
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.ExpectedCount.once
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

private const val API = "https://api.test/calendar/v3"
private const val TOKEN = "https://token.test/token"

class GoogleProviderTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val provider = GoogleProvider(GoogleCalendarClient(builder, "cid", "secret", API, TOKEN))

    private fun account(calendar: String? = "work@example.test") = LinkedAccount("google", "refresh-token", "r1", API, calendar)

    private fun event(id: String = "e1") =
        CreateEventRequest(id, "Shift", "d", "l", ZonedDateTime.parse("2025-07-28T12:00:00Z"), ZonedDateTime.parse("2025-07-28T18:00:00Z"))

    private fun expectToken() =
        server
            .expect(once(), requestTo(TOKEN))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().string(containsString("refresh_token=r1")))
            .andExpect(content().string(containsString("grant_type=refresh_token")))
            .andRespond(withSuccess("""{"access_token":"at1","expires_in":3600}""", MediaType.APPLICATION_JSON))

    @Test
    fun `links by proving the refresh token works`() {
        expectToken()
        server.expect(requestTo("$API/users/me/calendarList?minAccessRole=writer")).andExpect(header("Authorization", "Bearer at1"))
            .andRespond(withSuccess("""{"items":[]}""", MediaType.APPLICATION_JSON))

        val found = provider.discover(LinkRequest("google", authToken = "r1"))

        assertEquals(GoogleProvider.API, found.baseUrl)
        server.verify()
    }

    @Test
    fun `lists writable calendars by id and reuses the access token`() {
        expectToken() // once: the second call must not refresh again
        repeat(2) {
            server.expect(requestTo("$API/users/me/calendarList?minAccessRole=writer")).andRespond(
                withSuccess(
                    """{"items":[{"id":"primary","summary":"me@example.test"},{"id":"work@example.test","summary":"Work","summaryOverride":"My work"}]}""",
                    MediaType.APPLICATION_JSON,
                ),
            )
        }

        assertEquals(listOf("me@example.test" to "primary", "My work" to "work@example.test"), provider.listCalendars(account()).map { it.name to it.href })
        provider.listCalendars(account())
        server.verify()
    }

    @Test
    fun `inserts the event under the encoded id`() {
        expectToken()
        server.expect(requestTo("$API/calendars/work%40example.test/events"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().string(containsString("\"id\":\"appiecalckog\"")))
            .andExpect(content().string(containsString("\"dateTime\":\"2025-07-28T12:00:00Z\"")))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON))

        provider.putEvent(account(), event())
        server.verify()
    }

    @Test
    fun `replaces the event when the id exists`() {
        expectToken()
        server.expect(requestTo("$API/calendars/work%40example.test/events")).andRespond(withStatus(HttpStatus.CONFLICT))
        server.expect(requestTo("$API/calendars/work%40example.test/events/appiecalckog"))
            .andExpect(method(HttpMethod.PUT))
            .andExpect(content().string(containsString("\"status\":\"confirmed\"")))
            .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON))

        provider.putEvent(account(), event())
        server.verify()
    }

    @Test
    fun `deleting an event that is gone is fine`() {
        expectToken()
        server.expect(requestTo("$API/calendars/work%40example.test/events/appiecalckog")).andExpect(method(HttpMethod.DELETE)).andRespond(withStatus(HttpStatus.GONE))

        provider.deleteEvent(account(), "e1")
        server.verify()
    }

    @Test
    fun `a revoked refresh token asks the user to link again`() {
        server.expect(requestTo(TOKEN)).andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""{"error":"invalid_grant"}"""))

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, assertFailsWith<ResponseStatusException> { provider.listCalendars(account()) }.statusCode)
    }

    @Test
    fun `needs a selected calendar and a valid event id`() {
        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ResponseStatusException> { provider.putEvent(account(null), event()) }.statusCode)
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException> { provider.deleteEvent(account(), "../x") }.statusCode)
    }

    @Test
    fun `event ids map to valid distinct Google ids`() {
        assertEquals("appiecalckog", GoogleProvider.googleEventId("e1"))
        val ids = listOf("a", "shift-1", "Shift_1", "d6db162a-86dc-43d6-ac66-9f3657dae0dd", "x".repeat(100)).map(GoogleProvider::googleEventId)
        assertEquals(ids.size, ids.toSet().size)
        ids.forEach { assertTrue(it.matches(Regex("[0-9a-v]{5,1024}")), it) }
        assertNotEquals(GoogleProvider.googleEventId("a"), GoogleProvider.googleEventId("A"))
    }
}
