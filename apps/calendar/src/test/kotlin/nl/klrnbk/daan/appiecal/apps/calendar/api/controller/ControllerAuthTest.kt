package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.CalendarFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.CredentialsFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.EventFacade
import nl.klrnbk.security.SecurityAutoConfiguration
import nl.klrnbk.spring.SpringAutoConfiguration
import org.mockito.Mockito.verify
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import kotlin.test.Test

private const val EVENT = """{"eventId":"e1","title":"t","description":"d","location":"l","startDate":"2025-07-28T12:00:00Z","endDate":"2025-07-28T18:00:00Z"}"""

@WebMvcTest(CredentialsController::class, CalendarController::class, EventController::class, properties = [
    "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
    "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
])
@ImportAutoConfiguration(SecurityAutoConfiguration::class, SpringAutoConfiguration::class)
class ControllerAuthTest {
    @Autowired lateinit var mvc: MockMvc
    @MockitoBean lateinit var jwtDecoder: JwtDecoder
    @MockitoBean lateinit var credentials: CredentialsFacade
    @MockitoBean lateinit var calendar: CalendarFacade
    @MockitoBean lateinit var events: EventFacade

    private fun user(vararg scopes: String) = jwt().jwt { it.subject("alice") }.authorities(scopes.map { org.springframework.security.core.authority.SimpleGrantedAuthority("SCOPE_$it") })

    @Test
    fun `no token is 401`() {
        mvc.get("/v1/credentials/status").andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `a token without the app scope is 403`() {
        mvc.get("/v1/credentials/status") { with(user("openid")) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `the subject is the user id`() {
        mvc.get("/v1/credentials/status") { with(user("klrnbk:appiecal")) }.andExpect { status { isOk() } }
        verify(credentials).status("alice")
    }

    @Test
    fun `creating and deleting events needs the service account scope too`() {
        mvc.post("/v1/events/bob") { with(user("klrnbk:appiecal")); contentType = org.springframework.http.MediaType.APPLICATION_JSON; content = EVENT }
            .andExpect { status { isForbidden() } }
        mvc.delete("/v1/events/bob/delete?event-id=e1") { with(user("klrnbk:appiecal")) }.andExpect { status { isForbidden() } }
        mvc.post("/v1/events/bob") { with(user("klrnbk:appiecal", "goauthentik.io/service-account")); contentType = org.springframework.http.MediaType.APPLICATION_JSON; content = EVENT }
            .andExpect { status { isOk() } }
    }
}
