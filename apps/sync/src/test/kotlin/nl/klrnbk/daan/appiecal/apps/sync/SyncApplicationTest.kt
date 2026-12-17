package nl.klrnbk.daan.appiecal.apps.sync

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository
import kotlin.test.Test
import kotlin.test.assertEquals

class SyncApplicationTest : PostgresIntegrationTest() {
    @Autowired lateinit var registrations: ClientRegistrationRepository

    @Test
    fun contextLoads() {}

    @Test
    fun `the service token asks for both scopes the service routes need`() {
        // Authentik adds a scope only when it is asked for; without the second one every service route answers 403.
        assertEquals(
            setOf("klrnbk:appiecal", "goauthentik.io/service-account"),
            registrations.findByRegistrationId("appiecal")!!.scopes,
        )
    }
}
