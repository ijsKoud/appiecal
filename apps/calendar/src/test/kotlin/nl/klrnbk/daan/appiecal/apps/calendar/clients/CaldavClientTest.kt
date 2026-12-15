package nl.klrnbk.daan.appiecal.apps.calendar.clients

import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val BASE = "https://dav.example.test/dav"

class CaldavClientTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()

    // Private addresses allowed: the host is fake, so DNS lookups must be skipped.
    private val client = CaldavClient(builder, UrlGuard(CalendarProperties("", caldavAllowPrivate = true)))

    @Test
    fun `finds the principal and resolves a relative href`() {
        server
            .expect(requestTo(BASE))
            .andExpect(method(HttpMethod.valueOf("PROPFIND")))
            .andExpect(header("Authorization", "Basic abc"))
            .andRespond(
                withSuccess(
                    """<d:multistatus xmlns:d="DAV:"><d:response><d:propstat><d:prop><d:current-user-principal><d:href>/principals/me/</d:href></d:current-user-principal></d:prop></d:propstat></d:response></d:multistatus>""",
                    MediaType.APPLICATION_XML,
                ),
            )

        assertEquals("https://dav.example.test/principals/me/", client.getPrincipal(BASE, "Basic", "abc"))
        server.verify()
    }

    @Test
    fun `lists only calendars that hold events`() {
        server.expect(requestTo(BASE)).andExpect(header("Depth", "1")).andRespond(
            withSuccess(
                """<d:multistatus xmlns:d="DAV:" xmlns:c="urn:ietf:params:xml:ns:caldav">
                  <d:response><d:href>/cals/work/</d:href><d:propstat><d:prop><d:displayname>Work</d:displayname>
                    <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                    <c:supported-calendar-component-set><c:comp name="VEVENT"/></c:supported-calendar-component-set></d:prop></d:propstat></d:response>
                  <d:response><d:href>/cals/tasks/</d:href><d:propstat><d:prop><d:displayname>Tasks</d:displayname>
                    <d:resourcetype><d:collection/><c:calendar/></d:resourcetype>
                    <c:supported-calendar-component-set><c:comp name="VTODO"/></c:supported-calendar-component-set></d:prop></d:propstat></d:response>
                  <d:response><d:href>/cals/</d:href><d:propstat><d:prop><d:resourcetype><d:collection/></d:resourcetype></d:prop></d:propstat></d:response>
                </d:multistatus>""",
                MediaType.APPLICATION_XML,
            ),
        )

        assertEquals(listOf("Work" to "/cals/work/"), client.getCalendarList(BASE, "Basic", "abc"))
    }

    @Test
    fun `maps a 401 to a client error and a 500 to a bad gateway`() {
        server.expect(requestTo("$BASE/a.ics")).andRespond(withStatus(HttpStatus.UNAUTHORIZED))
        server.expect(requestTo("$BASE/b.ics")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR))

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, assertFailsWith<ResponseStatusException> { client.deleteEvent("$BASE/a.ics", "Basic", "x") }.statusCode)
        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { client.deleteEvent("$BASE/b.ics", "Basic", "x") }.statusCode)
    }
}
