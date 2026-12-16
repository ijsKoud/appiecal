package nl.klrnbk.daan.appiecal.apps.idp.api.service

import nl.klrnbk.daan.appiecal.apps.idp.PostgresIntegrationTest
import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraClient
import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraRejectedException
import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraUnavailableException
import nl.klrnbk.daan.appiecal.apps.idp.clients.models.EntraTokenResponse
import nl.klrnbk.daan.appiecal.apps.idp.datasource.EntraLink
import nl.klrnbk.daan.appiecal.apps.idp.datasource.EntraLinkRepository
import nl.klrnbk.daan.appiecal.apps.idp.datasource.LinkState
import nl.klrnbk.daan.appiecal.apps.idp.helpers.EncryptionHelper
import org.mockito.Mockito.doReturn
import org.mockito.Mockito.never
import org.mockito.Mockito.reset
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import java.util.concurrent.Executors
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull

class EntraLinkServiceTest : PostgresIntegrationTest() {
    @Autowired lateinit var service: EntraLinkService
    @Autowired lateinit var repository: EntraLinkRepository
    @Autowired lateinit var encryption: EncryptionHelper
    @MockitoBean lateinit var entra: EntraClient

    @BeforeTest
    fun clean() {
        reset(entra)
        repository.deleteAll()
    }

    private fun linkWithToken(expiresAt: Instant, state: LinkState = LinkState.LINKED) =
        repository.save(EntraLink("u", encryption.encrypt("access-0"), encryption.encrypt("refresh-0"), expiresAt, state))

    private fun soon() = Instant.now().plusSeconds(10)
    private fun expired() = Instant.now().minusSeconds(10)
    private fun refreshBefore() = Instant.now().plusSeconds(60)

    @Test
    fun `linking stores both tokens encrypted and replaces an earlier link`() {
        `when`(entra.exchangeCode("c1")).thenReturn(EntraTokenResponse("a1", "r1", 3600))
        `when`(entra.exchangeCode("c2")).thenReturn(EntraTokenResponse("a2", "r2", 3600))

        service.link("u", "c1")
        val first = repository.findById("u").get()
        assertNotEquals("a1", first.accessToken)
        assertNotEquals("r1", first.refreshToken)
        assertEquals("r1", encryption.decrypt(first.refreshToken))

        linkWithToken(expired(), LinkState.NEEDS_RELINK)
        service.link("u", "c2")
        val second = repository.findById("u").get()
        assertEquals("a2", encryption.decrypt(second.accessToken))
        assertEquals(LinkState.LINKED, second.state)
        assertEquals(1, repository.count())
    }

    @Test
    fun `a rejected login code is a 400`() {
        `when`(entra.exchangeCode("bad")).thenThrow(EntraRejectedException("invalid_grant", null))

        assertEquals(HttpStatus.BAD_REQUEST, assertFailsWith<ResponseStatusException> { service.link("u", "bad") }.statusCode)
    }

    @Test
    fun `a token that is still fresh is returned without asking Entra`() {
        linkWithToken(Instant.now().plusSeconds(3600))

        assertEquals("access-0", service.accessToken("u", refreshBefore()))
        verify(entra, never()).refresh("refresh-0")
    }

    @Test
    fun `an expiring token is refreshed and the rotated refresh token kept`() {
        linkWithToken(soon())
        `when`(entra.refresh("refresh-0")).thenReturn(EntraTokenResponse("access-1", "refresh-1", 3600))

        assertEquals("access-1", service.accessToken("u", refreshBefore()))

        val row = repository.findById("u").get()
        assertEquals("refresh-1", encryption.decrypt(row.refreshToken))
        assertNotNull(row.lastRefreshedAt)
    }

    @Test
    fun `a refresh response without a new refresh token keeps the old one`() {
        linkWithToken(soon())
        `when`(entra.refresh("refresh-0")).thenReturn(EntraTokenResponse("access-1", null, 3600))

        service.accessToken("u", refreshBefore())

        assertEquals("refresh-0", encryption.decrypt(repository.findById("u").get().refreshToken))
    }

    @Test
    fun `a refresh token Entra rejects marks the link as needing a login and is not tried again`() {
        linkWithToken(expired())
        `when`(entra.refresh("refresh-0")).thenThrow(EntraRejectedException("invalid_grant", "expired"))

        assertFailsWith<RelinkRequiredException> { service.accessToken("u", refreshBefore()) }
        assertFailsWith<RelinkRequiredException> { service.accessToken("u", refreshBefore()) }

        assertEquals(LinkState.NEEDS_RELINK, repository.findById("u").get().state)
        verify(entra, times(1)).refresh("refresh-0")
    }

    @Test
    fun `Entra being down degrades the link but a token that still works is returned`() {
        linkWithToken(soon())
        `when`(entra.refresh("refresh-0")).thenThrow(EntraUnavailableException("down"))

        assertEquals("access-0", service.accessToken("u", refreshBefore()))

        val row = repository.findById("u").get()
        assertEquals(LinkState.DEGRADED, row.state)
        assertEquals("down", row.lastError)
    }

    @Test
    fun `Entra being down with an expired token is a 503, and the next success clears the degraded state`() {
        linkWithToken(expired())
        `when`(entra.refresh("refresh-0")).thenThrow(EntraUnavailableException("down"))

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertFailsWith<ResponseStatusException> { service.accessToken("u", refreshBefore()) }.statusCode)
        assertEquals(LinkState.DEGRADED, repository.findById("u").get().state)

        doReturn(EntraTokenResponse("access-1", "refresh-1", 3600)).`when`(entra).refresh("refresh-0") // `when` would call the stub that throws
        service.accessToken("u", refreshBefore())
        assertEquals(LinkState.LINKED, repository.findById("u").get().state)
    }

    @Test
    fun `two refreshes at once ask Entra once`() {
        linkWithToken(expired())
        `when`(entra.refresh("refresh-0")).thenAnswer {
            Thread.sleep(300)
            EntraTokenResponse("access-1", "refresh-1", 3600)
        }

        val pool = Executors.newFixedThreadPool(2)
        val results = (1..2).map { pool.submit<String> { service.accessToken("u", refreshBefore()) } }.map { it.get() }
        pool.shutdown()

        assertEquals(listOf("access-1", "access-1"), results)
        verify(entra, times(1)).refresh("refresh-0")
    }

    @Test
    fun `unlinking a user that is not linked is a 404`() {
        assertEquals(HttpStatus.NOT_FOUND, assertFailsWith<ResponseStatusException> { service.unlink("nobody") }.statusCode)
        assertFailsWith<ResponseStatusException> { service.accessToken("nobody", refreshBefore()) }
    }

    @Test
    fun `lists the users whose token expires within the window`() {
        linkWithToken(soon())
        repository.save(EntraLink("late", "a", "r", Instant.now().plusSeconds(7200)))

        assertEquals(listOf("u"), service.expiringUserIds(java.time.Duration.ofMinutes(20)))
    }
}
