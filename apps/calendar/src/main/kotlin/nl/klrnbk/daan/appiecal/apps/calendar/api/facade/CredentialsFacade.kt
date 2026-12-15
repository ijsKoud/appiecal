package nl.klrnbk.daan.appiecal.apps.calendar.api.facade

import java.net.URI
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CaldavService
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarCredentialsService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class CredentialsFacade(
    private val credentials: CalendarCredentialsService,
    private val caldav: CaldavService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun link(
        userId: String,
        request: LinkRequest,
    ) {
        // Discovery doubles as the check that the credentials work.
        val (principal, homeSet) = caldav.discoverHomeSet(request.baseUrl, request.authScope, request.authToken)
        credentials.save(userId, request.provider, request.authScope, request.authToken, request.baseUrl, principal, homeSet)
        logger.info("Linked CalDAV server to user={}; host={}", userId, URI(request.baseUrl).host)
    }

    fun unlink(userId: String) {
        credentials.remove(userId)
        logger.info("Unlinked CalDAV server from user={}", userId)
    }

    fun status(userId: String) = if (credentials.isLinked(userId)) "linked" else "not-linked"
}
