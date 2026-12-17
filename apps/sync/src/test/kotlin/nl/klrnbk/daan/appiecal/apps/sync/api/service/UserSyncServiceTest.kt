package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.AhStoreClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.CalendarClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.ScheduleClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.UserSyncBlockedException
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleActivity
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleResponse
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleShift
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleSyncResponse
import org.mockito.Mockito.mock
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

private val FROM = Instant.parse("2026-12-14T00:00:00Z")
private val TO = Instant.parse("2027-01-11T00:00:00Z")

private fun shift(
    id: String,
    code: String = "WRK",
) = ScheduleShift(
    id,
    "1148",
    FROM.plusSeconds(3600),
    FROM.plusSeconds(7200),
    emptyList(),
    listOf(ScheduleActivity("Vers", FROM.plusSeconds(3600), FROM.plusSeconds(7200), code, true)),
)

class UserSyncServiceTest {
    private var syncResponse = ScheduleSyncResponse(emptyList(), emptyList())
    private var stored = ScheduleResponse(emptyList())
    private val written = mutableListOf<String>()
    private val removed = mutableListOf<String>()
    private var failWrite: ((String) -> Exception?) = { null }
    private var failRemove: ((String) -> Exception?) = { null }

    // Mockito's argument matchers do not mix with Kotlin's null checks, so the stubs answer by method name.
    private val scheduleClient =
        mock(ScheduleClient::class.java) { call ->
            when (call.method.name) {
                "sync" -> syncResponse
                else -> stored
            }
        }
    private val calendarClient =
        mock(CalendarClient::class.java) { call ->
            when (call.method.name) {
                "createEvent" -> {
                    val id = (call.arguments[1] as nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.CalendarEventRequest).eventId
                    failWrite(id)?.let { throw it }
                    written += id
                }
                else -> {
                    val id = call.arguments[1] as String
                    failRemove(id)?.let { throw it }
                    removed += id
                }
            }
            null // the client's methods return void
        }
    private val storeClient = mock(AhStoreClient::class.java) { throw ResponseStatusException(HttpStatus.BAD_GATEWAY) }
    private val service =
        UserSyncService(
            ScheduleService(scheduleClient),
            CalendarService(calendarClient),
            StoreService(storeClient, SyncProperties("https://schedule.invalid", "https://calendar.invalid")),
        )

    @Test
    fun `writes every shift, then removes the events of deleted shifts and of days that became absence`() {
        syncResponse = ScheduleSyncResponse(listOf(shift("a"), shift("b"), shift("off", "ABSENCE AH")), listOf("gone"))

        val result = service.sync("alice", FROM, TO)

        assertEquals(listOf("a", "b"), written)
        assertEquals(listOf("gone", "off"), removed)
        assertEquals(2, result.written)
        assertEquals(2, result.removed)
    }

    @Test
    fun `when an event cannot be written the others still are, nothing is removed and the run fails`() {
        syncResponse = ScheduleSyncResponse(listOf(shift("a"), shift("b")), listOf("gone"))
        failWrite = { if (it == "a") ResponseStatusException(HttpStatus.BAD_GATEWAY) else null }

        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { service.sync("alice", FROM, TO) }.statusCode)

        assertEquals(listOf("b"), written)
        assertEquals(emptyList(), removed)
    }

    @Test
    fun `a user whose calendar is not linked is blocked on the first event, not once per shift`() {
        syncResponse = ScheduleSyncResponse(listOf(shift("a"), shift("b")), emptyList())
        var attempts = 0
        failWrite = {
            attempts++
            UserSyncBlockedException(UserSyncBlockedException.CALENDAR_NOT_LINKED, "no calendar")
        }

        assertFailsWith<UserSyncBlockedException> { service.sync("alice", FROM, TO) }

        assertEquals(1, attempts)
    }

    @Test
    fun `a calendar service that is down stops the run at once`() {
        syncResponse = ScheduleSyncResponse(listOf(shift("a"), shift("b")), emptyList())
        var attempts = 0
        failWrite = {
            attempts++
            ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE)
        }

        assertFailsWith<ResponseStatusException> { service.sync("alice", FROM, TO) }

        assertEquals(1, attempts)
    }

    @Test
    fun `a removal that fails is reported, the other removals still run`() {
        syncResponse = ScheduleSyncResponse(listOf(shift("a")), listOf("x", "y"))
        failRemove = { if (it == "x") ResponseStatusException(HttpStatus.BAD_GATEWAY) else null }

        assertFailsWith<ResponseStatusException> { service.sync("alice", FROM, TO) }

        assertEquals(listOf("y"), removed)
    }

    @Test
    fun `writing the stored schedule skips absence days, asks nobody at AH and removes nothing`() {
        stored = ScheduleResponse(listOf(shift("a"), shift("off", "ABSENCE AH")))

        val result = service.write("alice", FROM, TO)

        assertEquals(listOf("a"), written)
        assertEquals(emptyList(), removed)
        assertEquals(1, result.written)
    }
}
