package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.CredentialsFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.GoogleConsentFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.GoogleCalendarClient
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.CalendarProperties
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.SignedState
import org.hamcrest.Matchers.containsString
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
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
import org.springframework.web.server.ResponseStatusException
import org.springframework.web.util.UriComponentsBuilder
import java.util.Base64
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

private const val REDIRECT = "https://calendar.example/v1/credentials/google/callback"

class GoogleConsentTest {
    private val builder = RestClient.builder()
    private val server = MockRestServiceServer.bindTo(builder).build()
    private val state = SignedState(CalendarProperties(Base64.getEncoder().encodeToString(ByteArray(32) { 1 })))
    private val service = GoogleConsentService(GoogleCalendarClient(builder, "cid", "secret", "https://api.test/v3", "https://token.test/token"), state, REDIRECT)
    private val credentials = mock(CredentialsFacade::class.java)
    private val facade = GoogleConsentFacade(service, credentials)

    private fun expectExchange(body: String = """{"access_token":"at","refresh_token":"rt1"}""", status: HttpStatus = HttpStatus.OK) =
        server
            .expect(requestTo("https://token.test/token"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(content().string(containsString("code=the-code")))
            .andExpect(content().string(containsString("grant_type=authorization_code")))
            .andExpect(content().string(containsString("redirect_uri=")))
            .andRespond(withStatus(status).contentType(MediaType.APPLICATION_JSON).body(body))

    @Test
    fun `the consent URL asks for offline access with a state that names the user`() {
        val url = UriComponentsBuilder.fromUriString(service.consentUrl("alice")).build()
        val q = url.queryParams

        assertEquals("accounts.google.com", url.host)
        assertEquals("cid", q.getFirst("client_id"))
        assertEquals("offline", q.getFirst("access_type"))
        assertEquals("consent", q.getFirst("prompt"))
        assertTrue(q.getFirst("scope")!!.contains("calendar.events"))
        assertEquals("alice", service.userFromState(java.net.URLDecoder.decode(q.getFirst("state")!!, "UTF-8")))
    }

    @Test
    fun `a finished consent links the user with the refresh token`() {
        expectExchange()

        assertTrue(facade.callback("the-code", state.sign("alice"), null))
        verify(credentials).link("alice", LinkRequest("google", authToken = "rt1"))
    }

    @Test
    fun `a forged state, a denied consent or a failed exchange link nothing`() {
        expectExchange(status = HttpStatus.BAD_REQUEST, body = """{"error":"invalid_grant"}""")

        assertFalse(facade.callback("the-code", "forged", null))
        assertFalse(facade.callback(null, state.sign("alice"), "access_denied"))
        assertFalse(facade.callback("the-code", state.sign("alice"), null))
        verifyNoInteractions(credentials)
    }

    @Test
    fun `no refresh token in the answer is an error with a hint`() {
        expectExchange(body = """{"access_token":"at"}""")

        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, assertFailsWith<ResponseStatusException> { service.refreshTokenFor("the-code") }.statusCode)
    }
}
