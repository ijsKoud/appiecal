package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.http.HttpMethod
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val FROM = Instant.parse("2026-12-14T00:00:00Z")
private val TO = Instant.parse("2026-12-21T00:00:00Z")
private const val URL = "https://schedule.example/v1/sync/alice?start-date=2026-12-14T00%3A00%3A00Z&end-date=2026-12-21T00%3A00%3A00Z"
private const val PROBLEM = "application/problem+json"

class ScheduleClientTest {
    private val builder = RestClient.builder().baseUrl("https://schedule.example")
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val client = ScheduleClient(builder.build())

    @Test
    fun `syncs a user and reads the shifts and the deleted ids`() {
        server.expect(requestTo(URL)).andExpect(method(HttpMethod.POST)).andRespond(
            withSuccess(
                """{"shifts":[{"id":"s1","storeId":"1148","startDate":"2026-12-14T07:00:00Z","endDate":"2026-12-14T11:00:00Z","departments":["Vers"],
                    "activities":[{"description":"Vers","startDate":"2026-12-14T07:00:00Z","endDate":"2026-12-14T11:00:00Z","timeCode":"WRK","paid":true,"id":"a","department":"Vers"}]}],
                    "created":1,"updated":0,"deleted":["gone"]}""",
                MediaType.APPLICATION_JSON,
            ),
        )

        val result = client.sync("alice", FROM, TO)

        assertEquals("s1", result.shifts.single().id)
        assertEquals("WRK", result.shifts.single().activities.single().timeCode)
        assertEquals(listOf("gone"), result.deleted)
    }

    @Test
    fun `a missing AH login blocks the user, with the code the schedule service gave`() {
        server.expect(requestTo(URL)).andRespond(
            withStatus(HttpStatus.CONFLICT).contentType(MediaType.parseMediaType(PROBLEM))
                .body("""{"title":"AH login required","status":409,"detail":"log in again","code":"entra-relink-required"}"""),
        )

        val e = assertFailsWith<UserSyncBlockedException> { client.sync("alice", FROM, TO) }

        assertEquals("entra-relink-required", e.code)
    }

    @Test
    fun `a 409 without a login code is a clash with another sync, not a blocked user`() {
        server.expect(requestTo(URL)).andRespond(
            withStatus(HttpStatus.CONFLICT).contentType(MediaType.parseMediaType(PROBLEM)).body("""{"status":409,"detail":"Another sync of this user is running"}"""),
        )

        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ResponseStatusException> { client.sync("alice", FROM, TO) }.statusCode)
    }

    @Test
    fun `retries once on a server error, then reports the service as unavailable`() {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertFailsWith<ResponseStatusException> { client.sync("alice", FROM, TO) }.statusCode)
        server.verify()
    }

    @Test
    fun `reads the stored shifts without syncing`() {
        server
            .expect(requestTo("https://schedule.example/v1/schedule/alice?start-date=2026-12-14T00%3A00%3A00Z&end-date=2026-12-21T00%3A00%3A00Z"))
            .andExpect(method(HttpMethod.GET))
            .andRespond(withSuccess("""{"shifts":[],"amount":0}""", MediaType.APPLICATION_JSON))

        assertEquals(emptyList(), client.shifts("alice", FROM, TO).shifts)
    }
}
