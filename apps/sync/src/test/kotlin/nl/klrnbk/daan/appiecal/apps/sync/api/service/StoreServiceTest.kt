package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.AhStoreClient
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.AhStoreResponse
import org.mockito.Mockito.mock
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class StoreServiceTest {
    private var calls = 0
    private var failing = false

    // Mockito's argument matchers do not mix with Kotlin's null checks, so the stub answers by method.
    private val client =
        mock(AhStoreClient::class.java) {
            calls++
            if (failing) throw ResponseStatusException(HttpStatus.BAD_GATEWAY)
            AhStoreResponse.Store(1148, "AH", AhStoreResponse.Address("Dorpsstraat", "Utrecht", "3511 AB", "NLD", "12", "a"))
        }
    private val service = StoreService(client, SyncProperties("https://schedule.invalid", "https://calendar.invalid"))

    @Test
    fun `describes the store and asks AH only once`() {
        val store = service.find("1148")!!

        assertEquals("Dorpsstraat", store.name)
        assertEquals("Dorpsstraat 12a, 3511 AB Utrecht, Nederland", store.address)
        service.find("1148")
        assertEquals(1, calls)
    }

    @Test
    fun `when AH cannot tell there are no details, and it is not asked again at once`() {
        failing = true

        assertNull(service.find("1148"))
        assertNull(service.find("1148"))
        assertEquals(1, calls)
    }

    @Test
    fun `a store id that is not a number has no details and costs no call`() {
        assertNull(service.find("abc"))
        assertEquals(0, calls)
    }
}
