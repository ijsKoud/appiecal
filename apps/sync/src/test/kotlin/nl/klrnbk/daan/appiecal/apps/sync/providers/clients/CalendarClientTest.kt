package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.CalendarEventRequest
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val EVENT =
    CalendarEventRequest("s1", "Shift", "details", "Street 1", Instant.parse("2026-12-14T07:00:00Z"), Instant.parse("2026-12-14T11:00:00Z"))

class CalendarClientTest {
    private val builder = RestClient.builder().baseUrl("https://calendar.example")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val client = CalendarClient(builder.build())

    @Test
    fun `writes an event with its id, times and location`() {
        server
            .expect(requestTo("https://calendar.example/v1/events/alice"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.eventId").value("s1"))
            .andExpect(jsonPath("$.startDate").value("2026-12-14T07:00:00Z"))
            .andExpect(jsonPath("$.location").value("Street 1"))
            .andRespond(withSuccess("s1", org.springframework.http.MediaType.APPLICATION_JSON))

        client.createEvent("alice", EVENT)

        server.verify()
    }

    @Test
    fun `deletes an event by id`() {
        server
            .expect(requestTo("https://calendar.example/v1/events/alice/delete?event-id=s1"))
            .andExpect(method(HttpMethod.DELETE))
            .andRespond(withStatus(HttpStatus.NO_CONTENT))

        client.deleteEvent("alice", "s1")

        server.verify()
    }

    @Test
    fun `what the user has to fix blocks the user, with a code per cause`() {
        fun blocked(status: HttpStatus): String {
            server.reset()
            server.expect(requestTo("https://calendar.example/v1/events/alice")).andRespond(withStatus(status))
            return assertFailsWith<UserSyncBlockedException> { client.createEvent("alice", EVENT) }.code
        }

        assertEquals("calendar-not-linked", blocked(HttpStatus.FORBIDDEN))
        assertEquals("calendar-not-ready", blocked(HttpStatus.CONFLICT))
        assertEquals("calendar-rejected", blocked(HttpStatus.UNPROCESSABLE_ENTITY))
    }

    @Test
    fun `a calendar server error is retried once, then the service is unavailable`() {
        server.expect(requestTo("https://calendar.example/v1/events/alice")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        server.expect(requestTo("https://calendar.example/v1/events/alice")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertFailsWith<ResponseStatusException> { client.createEvent("alice", EVENT) }.statusCode)
    }
}
