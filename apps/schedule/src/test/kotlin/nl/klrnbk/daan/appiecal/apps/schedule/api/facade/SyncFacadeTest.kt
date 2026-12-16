package nl.klrnbk.daan.appiecal.apps.schedule.api.facade

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ReconcileResult
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.AhScheduleService
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.IdpService
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.ShiftService
import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.EntraLoginRequiredException
import org.mockito.Mockito.mock
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.OffsetDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class SyncFacadeTest {
    private val from = OffsetDateTime.parse("2026-12-14T00:00:00+01:00")
    private val to = from.plusDays(7)
    private val calls = mutableListOf<String>()

    // Mockito's argument matchers do not mix with Kotlin's null checks, so the stubs answer by method name.
    private fun facade(
        idp: (String) -> String = { "token" },
        reconcile: () -> ReconcileResult = { ReconcileResult(emptyList(), 1, 0, listOf("gone")) },
    ) = SyncFacade(
        mock(IdpService::class.java) { call -> calls += "idp"; idp(call.arguments[0] as String) },
        mock(AhScheduleService::class.java) { call -> calls += "ah"; emptyList<FetchedShift>().takeIf { call.method.name == "shifts" } },
        mock(ShiftService::class.java) { calls += "store"; reconcile() },
        ScheduleProperties(idpUrl = "https://idp.invalid"),
    )

    @Test
    fun `fetches with the user's token and reports what changed`() {
        val result = facade().sync("alice", from, to)

        assertEquals(listOf("idp", "ah", "store"), calls)
        assertEquals(1, result.created)
        assertEquals(listOf("gone"), result.deleted)
    }

    @Test
    fun `nothing is stored when the user's login does not work`() {
        val facade = facade(idp = { throw EntraLoginRequiredException(EntraLoginRequiredException.RELINK_REQUIRED, "log in") })

        assertFailsWith<EntraLoginRequiredException> { facade.sync("alice", from, to) }

        assertTrue("store" !in calls)
    }

    @Test
    fun `a sync that loses the race to another sync of the user is a 409`() {
        val facade = facade(reconcile = { throw DataIntegrityViolationException("duplicate") })

        assertEquals(HttpStatus.CONFLICT, assertFailsWith<ResponseStatusException> { facade.sync("alice", from, to) }.statusCode)
    }

    @Test
    fun `a backwards or oversized period is rejected before anything is called`() {
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException> { facade().sync("alice", to, from) }.statusCode)
        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException> { facade().sync("alice", from, from.plusDays(400)) }.statusCode)
        assertEquals(emptyList(), calls)
    }
}
