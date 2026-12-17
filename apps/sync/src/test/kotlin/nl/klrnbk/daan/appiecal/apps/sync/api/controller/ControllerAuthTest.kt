package nl.klrnbk.daan.appiecal.apps.sync.api.controller

import nl.klrnbk.daan.appiecal.apps.sync.api.facade.SyncFacade
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.AutomaticSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.UserSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.UserSyncBlockedException
import nl.klrnbk.security.SecurityAutoConfiguration
import nl.klrnbk.spring.SpringAutoConfiguration
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.autoconfigure.ImportAutoConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.http.MediaType
import org.springframework.security.core.authority.SimpleGrantedAuthority
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import kotlin.test.Test

@WebMvcTest(
    SyncController::class,
    AutomaticSyncController::class,
    properties = [
        "spring.security.oauth2.resourceserver.jwt.issuer-uri=https://auth.example/application/o/test/",
        "spring.security.oauth2.resourceserver.jwt.audiences=test-client",
    ],
)
@ImportAutoConfiguration(SecurityAutoConfiguration::class, SpringAutoConfiguration::class)
class ControllerAuthTest {
    @Autowired lateinit var mvc: MockMvc
    @MockitoBean lateinit var jwtDecoder: JwtDecoder
    @MockitoBean lateinit var facade: SyncFacade

    private fun user(vararg scopes: String) = jwt().jwt { it.subject("alice") }.authorities(scopes.map { SimpleGrantedAuthority("SCOPE_$it") })

    private val app = "klrnbk:appiecal"
    private val serviceAccount = "goauthentik.io/service-account"

    @Test
    fun `no token is 401 and a token without the app scope is 403`() {
        mvc.post("/v1/sync/manual").andExpect { status { isUnauthorized() } }
        mvc.post("/v1/sync/manual") { with(user("openid")) }.andExpect { status { isForbidden() } }
    }

    @Test
    fun `the token subject is the user whose calendar is synced`() {
        `when`(facade.sync("alice")).thenReturn(UserSyncResponse(2, 1))

        mvc.post("/v1/sync/manual") { with(user(app)) }.andExpect {
            status { isOk() }
            jsonPath("$.written") { value(2) }
        }

        mvc.post("/v1/sync/force-calendar-sync") { with(user(app)) }.andExpect { status { isOk() } }
        verify(facade).writeStored("alice")
    }

    @Test
    fun `syncing someone else and the scheduled run need a service account`() {
        mvc.post("/v1/sync/users/bob") { with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.post("/v1/sync/automatic/trigger") { with(user(app)) }.andExpect { status { isForbidden() } }
        mvc.post("/v1/sync/users/bob") { with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
        mvc.post("/v1/sync/automatic/trigger") { with(user(app, serviceAccount)) }.andExpect { status { isOk() } }
    }

    @Test
    fun `the scheduled sync is switched on and read for the caller`() {
        `when`(facade.setAutomatic("alice", true)).thenReturn(AutomaticSyncResponse(true))
        `when`(facade.isAutomatic("alice")).thenReturn(AutomaticSyncResponse(true))

        mvc.put("/v1/sync/automatic") {
            with(user(app))
            contentType = MediaType.APPLICATION_JSON
            content = """{"enabled":true}"""
        }.andExpect { status { isOk() } }
        mvc.get("/v1/sync/automatic") { with(user(app)) }.andExpect { jsonPath("$.enabled") { value(true) } }
    }

    @Test
    fun `a user who has to act is a 409 with a code the front-end can recognise`() {
        `when`(facade.sync("alice")).thenThrow(UserSyncBlockedException("calendar-not-linked", "no calendar"))

        mvc.post("/v1/sync/manual") { with(user(app)) }.andExpect {
            status { isConflict() }
            content { contentTypeCompatibleWith("application/problem+json") }
            jsonPath("$.code") { value("calendar-not-linked") }
        }
    }
}
