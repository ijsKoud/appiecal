package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.CaldavClient
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.UrlGuard
import org.springframework.http.HttpMethod
import org.springframework.web.client.RestClient
import org.springframework.web.client.HttpClientErrorException
import org.testcontainers.containers.GenericContainer
import org.testcontainers.containers.wait.strategy.Wait
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.utility.MountableFile
import java.time.ZonedDateTime
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** Runs the CalDAV provider against a real Radicale (config in local/radicale; user dev / password dev). Skipped without Docker. */
@Testcontainers(disabledWithoutDocker = true)
class RadicaleIntegrationTest {
    companion object {
        @Container
        @JvmStatic
        val radicale: GenericContainer<*> =
            GenericContainer("tomsquest/docker-radicale:latest")
                .withExposedPorts(5232)
                .withCopyFileToContainer(MountableFile.forHostPath("../../local/radicale/config"), "/config/config")
                .withCopyFileToContainer(MountableFile.forHostPath("../../local/radicale/users"), "/config/users")
                .waitingFor(Wait.forHttp("/.web/").forStatusCode(200))
    }

    private val base get() = "http://${radicale.host}:${radicale.getMappedPort(5232)}"
    private val auth = "Basic " + java.util.Base64.getEncoder().encodeToString("dev:dev".toByteArray())
    private val raw = RestClient.create()
    private val provider =
        CaldavProvider(CaldavClient(RestClient.builder(), UrlGuard(CalendarProperties("", caldavAllowPrivate = true))), IcalService())

    private fun get(path: String) = raw.get().uri(base + path).header("Authorization", auth).retrieve().body(String::class.java)

    @Test
    fun `links, lists, writes and deletes an event on a real server`() {
        // A user creates a calendar in their calendar app; we only list and write.
        raw
            .method(HttpMethod.valueOf("MKCOL"))
            .uri("$base/dev/work/")
            .header("Authorization", auth)
            .header("Content-Type", "application/xml")
            .body(
                """<mkcol xmlns="DAV:" xmlns:C="urn:ietf:params:xml:ns:caldav"><set><prop><resourcetype><collection/><C:calendar/></resourcetype>
                <displayname>Work</displayname><C:supported-calendar-component-set><C:comp name="VEVENT"/></C:supported-calendar-component-set></prop></set></mkcol>""",
            ).retrieve()
            .toBodilessEntity()

        val found = provider.discover(LinkRequest("caldav", "$base/", "Basic", auth.removePrefix("Basic ")))
        assertEquals("$base/dev/", found.principalUrl)
        assertEquals("$base/dev/", found.homeSetUrl)

        val account = LinkedAccount("caldav", "Basic", auth.removePrefix("Basic "), found.homeSetUrl, null)
        val calendars = provider.listCalendars(account)
        assertEquals(listOf("Work" to "/dev/work/"), calendars.map { it.name to it.href })

        val selected = account.copy(calendarUrl = "$base/dev/work/")
        provider.putEvent(selected, CreateEventRequest("shift-1", "Shift", "Operatie", "Soendaplein", ZonedDateTime.parse("2025-07-28T12:00:00Z"), ZonedDateTime.parse("2025-07-28T18:00:00Z")))
        val ics = get("/dev/work/shift-1.ics")!!
        assertContains(ics, "UID:shift-1")
        assertContains(ics, "SUMMARY:Shift")

        // Same id again replaces it instead of failing.
        provider.putEvent(selected, CreateEventRequest("shift-1", "Shift v2", "d", "l", ZonedDateTime.parse("2025-07-28T12:00:00Z"), ZonedDateTime.parse("2025-07-28T18:00:00Z")))
        assertContains(get("/dev/work/shift-1.ics")!!, "SUMMARY:Shift v2")

        provider.deleteEvent(selected, "shift-1")
        assertFailsWith<HttpClientErrorException.NotFound> { get("/dev/work/shift-1.ics") }
    }

    @Test
    fun `wrong credentials are rejected`() {
        assertFailsWith<org.springframework.web.server.ResponseStatusException> { provider.discover(LinkRequest("caldav", "$base/", "Basic", "bm9wZTpub3Bl")) }
    }
}
