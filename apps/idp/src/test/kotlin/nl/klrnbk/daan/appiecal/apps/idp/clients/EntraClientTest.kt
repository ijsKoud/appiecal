package nl.klrnbk.daan.appiecal.apps.idp.clients

import nl.klrnbk.daan.appiecal.apps.idp.config.EntraProperties
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val TOKEN_URL = "https://entra.example/tenant-1/oauth2/v2.0/token"
private const val OK = """{"access_token":"a","refresh_token":"r","expires_in":3600,"id_token":"ignored"}"""

class EntraClientTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val client =
        EntraClient(
            builder,
            EntraProperties("https://login.example", "https://entra.example", "tenant-1", "client-1", "openid offline_access", "http://localhost"),
        )

    @Test
    fun `trades a code for tokens`() {
        server
            .expect(requestTo(TOKEN_URL))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().formDataContains(mapOf("grant_type" to "authorization_code", "code" to "abc", "client_id" to "client-1", "redirect_uri" to "http://localhost")))
            .andRespond(withSuccess(OK, MediaType.APPLICATION_JSON))

        val token = client.exchangeCode("abc")

        assertEquals("a", token.accessToken)
        assertEquals("r", token.refreshToken)
        assertEquals(3600, token.expiresIn)
    }

    @Test
    fun `invalid_grant on refresh means the user must log in again`() {
        server
            .expect(requestTo(TOKEN_URL))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""{"error":"invalid_grant","error_description":"expired"}"""))

        val e = assertFailsWith<EntraRejectedException> { client.refresh("old") }

        assertTrue(e.needsLogin)
        server.verify() // a 4xx is not retried
    }

    @Test
    fun `a rejected request that is our own mistake does not ask for a login`() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("""{"error":"invalid_client"}"""))

        assertFalse(assertFailsWith<EntraRejectedException> { client.refresh("old") }.needsLogin)
    }

    @Test
    fun `retries once on a server error`() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.BAD_GATEWAY))
        server.expect(requestTo(TOKEN_URL)).andRespond(withSuccess(OK, MediaType.APPLICATION_JSON))

        assertEquals("a", client.refresh("old").accessToken)
        server.verify()
    }

    @Test
    fun `gives up after the retry`() {
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        server.expect(requestTo(TOKEN_URL)).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))

        assertFailsWith<EntraUnavailableException> { client.refresh("old") }
    }
}
