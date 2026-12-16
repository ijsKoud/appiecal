package nl.klrnbk.daan.appiecal.apps.schedule

import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import kotlin.test.Test

/** The whole service with its security and docs wired: the routes are documented, with the errors a caller must handle. */
@AutoConfigureMockMvc
class OpenApiTest : PostgresIntegrationTest() {
    @Autowired lateinit var mvc: MockMvc

    @Test
    fun `the api docs list the routes and the login error`() {
        mvc.get("/v3/api-docs").andExpect {
            status { isOk() }
            content { string(org.hamcrest.Matchers.containsString("/v1/sync/{userId}")) }
            content { string(org.hamcrest.Matchers.containsString("/v1/raw-request/formatted-schedule")) }
            content { string(org.hamcrest.Matchers.containsString("entra-relink-required")) }
        }
    }

    @Test
    fun `the health probes are public and routes need a token`() {
        mvc.get("/actuator/health/liveness").andExpect { status { isOk() } }
        mvc.get("/v1/schedule/me").andExpect { status { isUnauthorized() } }
    }
}
