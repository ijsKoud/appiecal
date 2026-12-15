package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.GoogleConsentFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.GoogleConsentResponse
import nl.klrnbk.security.SecurityAutoConfiguration
import nl.klrnbk.spring.SpringAutoConfiguration
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import kotlin.test.Test

@WebMvcTest(
    GoogleConsentController::class,
    GoogleCallbackController::class,
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
        "klrnbk.security.unauthenticated-routes=/v1/credentials/google/callback",
        "appiecal.calendar.google.client-id=cid",
        "appiecal.calendar.google.return-url=https://app.example/settings",
    ],
)
@ImportAutoConfiguration(SecurityAutoConfiguration::class, SpringAutoConfiguration::class)
class GoogleControllerAuthTest {
    @Autowired lateinit var mvc: MockMvc

    @MockitoBean lateinit var jwtDecoder: JwtDecoder

    @MockitoBean lateinit var facade: GoogleConsentFacade

    @Test
    fun `authorize needs the app scope and returns the consent URL`() {
        `when`(facade.authorize("alice")).thenReturn(GoogleConsentResponse("https://accounts.google.com/x"))

        mvc.get("/v1/credentials/google/authorize").andExpect { status { isUnauthorized() } }
        mvc.get("/v1/credentials/google/authorize") { with(jwt().jwt { it.subject("alice") }) }.andExpect { status { isForbidden() } }
        mvc.get("/v1/credentials/google/authorize") {
            with(jwt().jwt { it.subject("alice") }.authorities(SimpleGrantedAuthority("SCOPE_klrnbk:appiecal")))
        }.andExpect { status { isOk() }; jsonPath("$.url") { value("https://accounts.google.com/x") } }
    }

    @Test
    fun `the callback is public and sends the browser back with the outcome`() {
        `when`(facade.callback("c", "s", null)).thenReturn(true)
        `when`(facade.callback(null, "s", "access_denied")).thenReturn(false)

        mvc.get("/v1/credentials/google/callback?code=c&state=s")
            .andExpect { status { isFound() }; header { string("Location", "https://app.example/settings?google=linked") } }
        mvc.get("/v1/credentials/google/callback?state=s&error=access_denied")
            .andExpect { status { isFound() }; header { string("Location", "https://app.example/settings?google=error") } }
    }
}
