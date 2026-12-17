package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients

import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private const val URL = "https://ah.example/stp/dex-graphql-prd"
private val FROM = Instant.parse("2026-12-14T00:00:00Z")
private val TO = Instant.parse("2026-12-21T00:00:00Z")

private const val SHIFTS =
    """{"data":{"scheduleOverview":{"shifts":[{"startTime":"2026-12-14T08:00:00","endTime":"2026-12-14T12:00:00","minutes":240,"storeId":"1148","teamNames":["OPERATIE"],"store":{"id":"1148"}}]}}}"""

class AhGraphqlClientTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val client = AhGraphqlClient(builder, ScheduleProperties(idpUrl = "https://idp.invalid", ahUrl = "https://ah.example"))

    @Test
    fun `asks for the period in AH local time with the user's token and reads the shifts`() {
        server
            .expect(requestTo(URL))
            .andExpect(header("Authorization", "Bearer tok"))
            .andExpect(content().string(org.hamcrest.Matchers.containsString("\"startDate\":\"2026-12-14T01:00:00\"")))
            .andRespond(withSuccess(SHIFTS, MediaType.APPLICATION_JSON))

        val shift = client.shifts("tok", FROM, TO).single()

        assertEquals("1148", shift.storeId)
        assertEquals(listOf("OPERATIE"), shift.teamNames)
    }

    @Test
    fun `no shifts is an empty list`() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""{"data":{"scheduleOverview":null}}""", MediaType.APPLICATION_JSON))

        assertEquals(emptyList(), client.shifts("tok", FROM, TO))
    }

    @Test
    fun `reads the activities of a store`() {
        server.expect(requestTo(URL)).andRespond(
            withSuccess(
                """{"data":{"scheduleByFilter":[{"startTime":"2026-12-14T08:00:00","endTime":"2026-12-14T12:00:00","description":"Vers","teamName":"VERS","timeCode":"WRK","unpaid":false}]}}""",
                MediaType.APPLICATION_JSON,
            ),
        )

        assertEquals("Vers", client.activities("tok", "1148", FROM, TO).single().description)
    }

    @Test
    fun `errors inside a 200 fail the call`() {
        server.expect(requestTo(URL)).andRespond(withSuccess("""{"data":null,"errors":[{"message":"boom"}]}""", MediaType.APPLICATION_JSON))

        val e = assertFailsWith<ResponseStatusException> { client.shifts("tok", FROM, TO) }

        assertEquals(HttpStatus.BAD_GATEWAY, e.statusCode)
    }

    @Test
    fun `a token AH refuses is a 502, not a retry`() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.UNAUTHORIZED))

        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { client.shifts("tok", FROM, TO) }.statusCode)
        server.verify()
    }

    @Test
    fun `retries once on a server error, then reports AH as unavailable`() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY))
        server.expect(requestTo(URL)).andRespond(withSuccess(SHIFTS, MediaType.APPLICATION_JSON))
        assertEquals(1, client.shifts("tok", FROM, TO).size)
        server.verify()

        server.reset()
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertFailsWith<ResponseStatusException> { client.shifts("tok", FROM, TO) }.statusCode)
    }
}
