package nl.klrnbk.daan.appiecal.apps.schedule.api.controller

import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.RawRequestFacade
import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.ScheduleFacade
import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.SyncFacade
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.EntraLoginRequiredException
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
import org.springframework.test.web.servlet.MockHttpServletRequestDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.time.OffsetDateTime
import kotlin.test.Test


@WebMvcTest(
    ScheduleController::class,
    SyncController::class,
    RawRequestController::class,
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
    ],
)
@ImportAutoConfiguration(SecurityAutoConfiguration::class, SpringAutoConfiguration::class)
class ControllerAuthTest {
    @Autowired lateinit var mvc: MockMvc
    @MockitoBean lateinit var jwtDecoder: JwtDecoder
    @MockitoBean lateinit var schedule: ScheduleFacade
    @MockitoBean lateinit var sync: SyncFacade
    @MockitoBean lateinit var raw: RawRequestFacade

    private fun user(vararg scopes: String) = jwt().jwt { it.subject("alice") }.authorities(scopes.map { SimpleGrantedAuthority("SCOPE_$it") })

    // Parameters, not a url string: MockMvc would encode the % of a `%2B` again.
    private fun MockHttpServletRequestDsl.period() {
        param("start-date", "2026-12-14T00:00:00+01:00")
        param("end-date", "2026-12-21T00:00:00+01:00")
    }

    private val app = "klrnbk:appiecal"
    private val serviceAccount = "goauthentik.io/service-account"

    @Test
    fun `no token is 401 and a token without the app scope is 403, also for the raw requests that used to be public`() {
        mvc.get("/v1/schedule/me") { period() }.andExpect { status { isUnauthorized() } }
        mvc.post("/v1/raw-request/raw-schedule") { period() }.andExpect { status { isUnauthorized() } }
        mvc.get("/v1/schedule/me") { period(); with(user("openid")) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `the token subject is the user id and the period is read with its offset`() {
        mvc.get("/v1/schedule/me") { period(); with(user(app)) }.andExpect { status { isOk() } }

        verify(schedule).get("alice", OffsetDateTime.parse("2026-12-14T00:00:00+01:00"), OffsetDateTime.parse("2026-12-21T00:00:00+01:00"))
    }

    @Test
    fun `other users' schedules and syncing need a service account`() {
        mvc.get("/v1/schedule/bob") { period(); with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.post("/v1/sync/bob") { period(); with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.get("/v1/schedule/bob") { period(); with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
        mvc.post("/v1/sync/bob") { period(); with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
    }

    @Test
    fun `a missing period is a 400`() {
        mvc.get("/v1/schedule/me") { with(user(app)) }.andExpect { status { isBadRequest() } }
    }

    @Test
    fun `a user without a working AH login is a 409 with a code the front-end can recognise`() {
        `when`(raw.raw(OffsetDateTime.parse("2026-12-14T00:00:00+01:00"), OffsetDateTime.parse("2026-12-21T00:00:00+01:00")))
            .thenThrow(EntraLoginRequiredException(EntraLoginRequiredException.RELINK_REQUIRED, "log in"))

        mvc.post("/v1/raw-request/raw-schedule") { period(); with(user(app)) }.andExpect {
            status { isConflict() }
            content { contentTypeCompatibleWith("application/problem+json") }
            jsonPath("$.code") { value("entra-relink-required") }
        }
    }
}
