package nl.klrnbk.daan.appiecal.apps.calendar

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import kotlin.test.Test

/** Boots the whole service against a real Postgres, so the Flyway migration and the JPA mapping are checked. Skipped without Docker. */
@SpringBootTest(
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "appiecal.calendar.encryption-key=AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=",
    ],
)
@Testcontainers(disabledWithoutDocker = true)
class CalendarApplicationTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine")
    }

    @org.springframework.beans.factory.annotation.Autowired
    lateinit var providers: nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarProviders

    @Test
    fun contextLoads() {
        providers.get("caldav")
        // Google needs a client id; without one it is not offered.
        kotlin.test.assertFailsWith<org.springframework.web.server.ResponseStatusException> { providers.get("google") }
    }
}
