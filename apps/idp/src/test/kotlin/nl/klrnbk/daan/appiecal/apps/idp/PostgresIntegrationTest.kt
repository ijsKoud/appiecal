package nl.klrnbk.daan.appiecal.apps.idp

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
        "appiecal.idp.encryption-key=AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=",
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
