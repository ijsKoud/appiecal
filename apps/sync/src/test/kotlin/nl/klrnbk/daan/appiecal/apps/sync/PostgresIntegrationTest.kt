package nl.klrnbk.daan.appiecal.apps.sync

import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.DockerClientFactory
import org.testcontainers.postgresql.PostgreSQLContainer

/** Boots the whole service against a real Postgres, so the Flyway migration and the JPA mapping are checked. Skipped without Docker. */
@SpringBootTest(
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "appiecal.sync.schedule-url=http://schedule.invalid",
        "appiecal.sync.calendar-url=http://calendar.invalid",
        "spring.security.oauth2.client.registration.appiecal.provider=authentik",
        "spring.security.oauth2.client.registration.appiecal.client-id=test",
        "spring.security.oauth2.client.registration.appiecal.client-secret=test",
        "spring.security.oauth2.client.registration.appiecal.authorization-grant-type=client_credentials",
        "spring.security.oauth2.client.provider.authentik.token-uri=https://auth.example/application/o/token/",
    ],
)
@Testcontainers(disabledWithoutDocker = true)
abstract class PostgresIntegrationTest {
    companion object {
        // Started once for all test classes: Spring caches the context, which keeps pointing at this container.
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine").apply { if (DockerClientFactory.instance().isDockerAvailable) start() }
    }
}
