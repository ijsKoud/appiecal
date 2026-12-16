package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients

import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.header
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.Instant
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class IdpClientTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val client = IdpClient(builder, ScheduleProperties(idpUrl = "https://idp.example"))

    @BeforeTest
    fun signIn() {
        val jwt = Jwt.withTokenValue("caller-token").header("alg", "none").subject("svc").issuedAt(Instant.now()).expiresAt(Instant.now().plusSeconds(60)).build()
        SecurityContextHolder.getContext().authentication = JwtAuthenticationToken(jwt)
    }

    @AfterTest
    fun signOut() = SecurityContextHolder.clearContext()

    @Test
    fun `fetches a user's token with the caller's own token`() {
        server
            .expect(requestTo("https://idp.example/v1/token/access-token/alice"))
            .andExpect(header("Authorization", "Bearer caller-token"))
            .andRespond(withSuccess("xxx.yyy", MediaType.TEXT_PLAIN))

        assertEquals("xxx.yyy", client.accessToken("alice"))
    }

    @Test
    fun `fetches the token of the caller`() {
        server.expect(requestTo("https://idp.example/v1/token/access-token/me")).andRespond(withSuccess("mine", MediaType.TEXT_PLAIN))

        assertEquals("mine", client.myAccessToken())
    }

    @Test
    fun `a dead login and a missing login both tell the user to log in, with different codes`() {
        server.expect(requestTo("https://idp.example/v1/token/access-token/a")).andRespond(withStatus(HttpStatus.CONFLICT))
        server.expect(requestTo("https://idp.example/v1/token/access-token/b")).andRespond(withStatus(HttpStatus.NOT_FOUND))

        val relink = assertFailsWith<EntraLoginRequiredException> { client.accessToken("a") }
        val missing = assertFailsWith<EntraLoginRequiredException> { client.accessToken("b") }

        assertEquals("entra-relink-required", relink.body.properties?.get("code"))
        assertEquals("entra-not-linked", missing.body.properties?.get("code"))
    }

    @Test
    fun `an idp that is down or refuses us is not the user's problem`() {
        server.expect(requestTo("https://idp.example/v1/token/access-token/a")).andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE))
        server.expect(requestTo("https://idp.example/v1/token/access-token/b")).andRespond(withStatus(HttpStatus.FORBIDDEN))

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, assertFailsWith<ResponseStatusException> { client.accessToken("a") }.statusCode)
        assertEquals(HttpStatus.BAD_GATEWAY, assertFailsWith<ResponseStatusException> { client.accessToken("b") }.statusCode)
    }
}
