package nl.klrnbk.daan.appiecal.apps.sync.api.facade

import nl.klrnbk.daan.appiecal.apps.sync.api.models.sync.UserSyncResult
import nl.klrnbk.daan.appiecal.apps.sync.api.service.AutomaticSyncService
import nl.klrnbk.daan.appiecal.apps.sync.api.service.UserSyncService
import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.UserSyncBlockedException
import org.mockito.Mockito.mock
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SyncFacadeTest {
    private val behaviour = mutableMapOf<String, () -> UserSyncResult>()
    private val ran = mutableListOf<String>()

    private val users =
        mock(UserSyncService::class.java) { call ->
            val id = call.arguments[0] as String
            ran += id
            behaviour.getValue(id)()
        }
    private val automatic =
        mock(AutomaticSyncService::class.java) { call ->
            if (call.method.name == "enabledUserIds") behaviour.keys.toList() else null
        }
    private val facade = SyncFacade(users, automatic, SyncProperties("https://schedule.invalid", "https://calendar.invalid"))

    @Test
    fun `one user that fails or must act first never stops the others, and each outcome is reported`() {
        behaviour["ok"] = { UserSyncResult(3, 1) }
        behaviour["relink"] = { throw UserSyncBlockedException("entra-relink-required", "log in") }
        behaviour["down"] = { throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "schedule is down") }
        behaviour["bug"] = { throw IllegalStateException("boom") }
        behaviour["last"] = { UserSyncResult(0, 0) }

        val result = facade.periodic()

        assertEquals(listOf("ok", "relink", "down", "bug", "last"), ran)
        assertEquals(2, result.synced)
        assertEquals(1, result.skipped)
        assertEquals(2, result.failed)
        val byId = result.users.associateBy { it.userId }
        assertEquals(3, byId.getValue("ok").written)
        assertEquals("entra-relink-required", byId.getValue("relink").code)
        assertEquals("schedule is down", byId.getValue("down").detail)
        assertNull(byId.getValue("bug").code)
    }

    @Test
    fun `nobody having it on is an empty run`() {
        val result = facade.periodic()

        assertEquals(0, result.synced + result.skipped + result.failed)
    }
}
