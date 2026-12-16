package nl.klrnbk.daan.appiecal.apps.idp.api.facade

import nl.klrnbk.daan.appiecal.apps.idp.api.models.responses.RefreshSummaryResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.service.EntraLinkService
import nl.klrnbk.daan.appiecal.apps.idp.api.service.RelinkRequiredException
import nl.klrnbk.daan.appiecal.apps.idp.config.IdpProperties
import org.mockito.Mockito.mock
import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import kotlin.test.Test
import kotlin.test.assertEquals

class TokenFacadeTest {
    // Mockito's argument matchers do not mix with Kotlin's null checks, so the stub decides by the user id.
    private val links =
        mock(EntraLinkService::class.java) { call ->
            when (call.method.name) {
                "expiringUserIds" -> listOf("ok", "dead", "down", "ok-too")
                "accessToken" ->
                    when (call.arguments[0]) {
                        "dead" -> throw RelinkRequiredException("log in")
                        "down" -> throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE)
                        else -> "token"
                    }
                else -> null
            }
        }

    @Test
    fun `the refresh run carries on after a user fails and counts each outcome`() {
        val summary = TokenFacade(links, IdpProperties("key")).refreshExpiring()

        assertEquals(RefreshSummaryResponse(checked = 4, failed = 1, needsRelink = 1), summary)
    }
}
