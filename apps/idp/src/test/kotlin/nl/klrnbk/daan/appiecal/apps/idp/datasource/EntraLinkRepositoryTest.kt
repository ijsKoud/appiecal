package nl.klrnbk.daan.appiecal.apps.idp.datasource

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.testcontainers.service.connection.ServiceConnection
import org.testcontainers.junit.jupiter.Container
import org.testcontainers.junit.jupiter.Testcontainers
import org.testcontainers.postgresql.PostgreSQLContainer
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@SpringBootTest(
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "appiecal.idp.encryption-key=AQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQEBAQE=",
    ],
)
@Testcontainers(disabledWithoutDocker = true)
class EntraLinkRepositoryTest {
    companion object {
        @Container
        @ServiceConnection
        @JvmStatic
        val postgres = PostgreSQLContainer("postgres:17-alpine")
    }

    @Autowired lateinit var repository: EntraLinkRepository

    @BeforeTest
    fun clean() = repository.deleteAll()

    private fun link(id: String, expiresAt: Instant, state: LinkState = LinkState.LINKED) =
        repository.save(EntraLink(id, "a", "r", expiresAt, state))

    @Test
    fun `finds links that expire soon but not the ones that need a new login`() {
        val now = Instant.now()
        link("soon", now.plusSeconds(60))
        link("later", now.plusSeconds(3600))
        link("degraded", now.minusSeconds(60), LinkState.DEGRADED)
        link("dead", now.minusSeconds(60), LinkState.NEEDS_RELINK)

        val found = repository.findByStateNotAndExpiresAtBefore(LinkState.NEEDS_RELINK, now.plusSeconds(600)).map { it.userId }

        assertEquals(setOf("soon", "degraded"), found.toSet())
    }

    @Test
    fun `reads back what was saved`() {
        val expires = Instant.parse("2026-12-16T10:00:00Z")
        link("u", expires)
        assertEquals(expires, repository.findById("u").get().expiresAt)
    }
}
