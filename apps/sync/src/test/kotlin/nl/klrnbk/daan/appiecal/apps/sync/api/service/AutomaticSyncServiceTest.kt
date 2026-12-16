package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.PostgresIntegrationTest
import nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.repositories.AutomaticSyncRepository
import org.springframework.beans.factory.annotation.Autowired
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class AutomaticSyncServiceTest : PostgresIntegrationTest() {
    @Autowired lateinit var service: AutomaticSyncService
    @Autowired lateinit var repository: AutomaticSyncRepository

    @BeforeTest
    fun clean() = repository.deleteAll()

    @Test
    fun `is off for a user who never set it`() {
        assertFalse(service.isEnabled("nobody"))
    }

    @Test
    fun `can be switched on and off again, one row per user`() {
        service.set("a", true)
        assertTrue(service.isEnabled("a"))

        service.set("a", false)
        assertFalse(service.isEnabled("a"))
        assertEquals(1, repository.count())
    }

    @Test
    fun `lists only the users that have it on`() {
        service.set("b", true)
        service.set("a", true)
        service.set("c", false)

        assertEquals(listOf("a", "b"), service.enabledUserIds())
    }
}
