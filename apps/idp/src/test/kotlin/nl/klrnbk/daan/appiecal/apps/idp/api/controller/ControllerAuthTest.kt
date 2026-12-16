package nl.klrnbk.daan.appiecal.apps.idp.api.controller

import nl.klrnbk.daan.appiecal.apps.idp.api.facade.EntraFacade
import nl.klrnbk.daan.appiecal.apps.idp.api.facade.TokenFacade
import nl.klrnbk.daan.appiecal.apps.idp.api.service.RelinkRequiredException
import nl.klrnbk.security.SecurityAutoConfiguration
import nl.klrnbk.spring.SpringAutoConfiguration
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.Test

@WebMvcTest(
    EntraController::class,
    TokenController::class,
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "klrnbk.security.unauthenticated-routes=/v1/entra/start",
    ],
)
@ImportAutoConfiguration(SecurityAutoConfiguration::class, SpringAutoConfiguration::class)
class ControllerAuthTest {
    @Autowired lateinit var mvc: MockMvc
    @MockitoBean lateinit var jwtDecoder: JwtDecoder
    @MockitoBean lateinit var entra: EntraFacade
    @MockitoBean lateinit var tokens: TokenFacade

    private fun user(vararg scopes: String) = jwt().jwt { it.subject("alice") }.authorities(scopes.map { SimpleGrantedAuthority("SCOPE_$it") })

    private val app = "klrnbk:appiecal"
    private val serviceAccount = "goauthentik.io/service-account"

    @Test
    fun `the login url needs no token`() {
        mvc.get("/v1/entra/start").andExpect { status { isOk() } }
    }

    @Test
    fun `no token is 401 and a token without the app scope is 403`() {
        mvc.get("/v1/entra/status").andExpect { status { isUnauthorized() } }
        mvc.get("/v1/entra/status") { with(user("openid")) }.andExpect { status { isForbidden() } }
        mvc.get("/v1/token/access-token/me") { with(user("openid")) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `the token subject is the user id`() {
        mvc.get("/v1/token/access-token/me") { with(user(app)) }.andExpect { status { isOk() } }
        mvc.post("/v1/token/force-refresh-token") { with(user(app)) }.andExpect { status { isOk() } }
        mvc.delete("/v1/token/revoke-tokens") { with(user(app)) }.andExpect { status { isNoContent() } }
        mvc.post("/v1/entra/end?code=abc") { with(user(app)) }.andExpect { status { isNoContent() } }

        verify(tokens).accessToken("alice")
        verify(tokens).forceRefresh("alice")
        verify(tokens).revoke("alice")
        verify(entra).link("alice", "abc")
    }

    @Test
    fun `other users' tokens and the refresh job need a service account`() {
        mvc.get("/v1/token/access-token/bob") { with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.post("/v1/token/refresh-expiring") { with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.get("/v1/token/access-token/bob") { with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
        mvc.post("/v1/token/refresh-expiring") { with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
        verify(tokens).accessToken("bob")
    }

    @Test
    fun `a dead login is a 409 with a code the front-end can recognise`() {
        `when`(tokens.accessToken("alice")).thenThrow(RelinkRequiredException("log in"))

        mvc.get("/v1/token/access-token/me") { with(user(app)) }.andExpect {
            status { isConflict() }
            content { contentTypeCompatibleWith("application/problem+json") }
            jsonPath("$.code") { value("entra-relink-required") }
        }
    }
}
