package nl.klrnbk.daan.appiecal.apps.calendar

import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarProviders
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.springframework.web.server.ResponseStatusException
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

/** The google provider is only registered when a client id is configured. Skipped without Docker. */
@SpringBootTest(
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "appiecal.calendar.encryption-key=AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=",
        "appiecal.calendar.google.client-id=cid",
        "appiecal.calendar.google.client-secret=secret",
        "appiecal.calendar.google.redirect-uri=https://calendar.example/v1/credentials/google/callback",
    ],
)
@Testcontainers(disabledWithoutDocker = true)
class GoogleProviderWiringTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine")

    }

    @Autowired lateinit var providers: CalendarProviders

    @Test
    fun `google is available next to caldav`() {
        assertEquals("google", providers.get("google").type)
        assertEquals("caldav", providers.get("caldav").type)
    }
}
