package nl.klrnbk.daan.appiecal.apps.idp.datasource

import nl.klrnbk.daan.appiecal.apps.idp.PostgresIntegrationTest
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class EntraLinkRepositoryTest : PostgresIntegrationTest() {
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
