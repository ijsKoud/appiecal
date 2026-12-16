package nl.klrnbk.daan.appiecal.apps.idp.api.facade

import nl.klrnbk.daan.appiecal.apps.idp.api.models.responses.LinkStatusResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.service.EntraLinkService
import nl.klrnbk.daan.appiecal.apps.idp.api.service.EntraLoginService
import nl.klrnbk.daan.appiecal.apps.idp.datasource.LinkState
import org.springframework.stereotype.Service

@Service
class EntraFacade(
    private val login: EntraLoginService,
    private val links: EntraLinkService,
) {
    fun loginUrl() = login.loginUrl()

    fun link(
        userId: String,
        code: String,
    ) = links.link(userId, code)

    fun status(userId: String): LinkStatusResponse {
        val link = links.find(userId) ?: return LinkStatusResponse("not-linked")
        val status =
            when (link.state) {
                LinkState.LINKED -> "linked"
                LinkState.DEGRADED -> "degraded"
                LinkState.NEEDS_RELINK -> "needs-relink"
            }
        return LinkStatusResponse(status, link.lastError, link.lastRefreshedAt)
    }
}
