package nl.klrnbk.daan.appiecal.apps.idp.api.facade

import nl.klrnbk.daan.appiecal.apps.idp.api.models.responses.RefreshSummaryResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.service.EntraLinkService
import nl.klrnbk.daan.appiecal.apps.idp.api.service.RelinkRequiredException
import nl.klrnbk.daan.appiecal.apps.idp.config.IdpProperties
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import java.time.Duration
import java.time.Instant

@Service
class TokenFacade(
    private val links: EntraLinkService,
    private val properties: IdpProperties,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Refreshed first when it expires within the next minute, so callers get a token that lasts for their request. */
    fun accessToken(userId: String) = links.accessToken(userId, Instant.now().plus(EXPIRY_MARGIN))

    fun forceRefresh(userId: String) = links.accessToken(userId, Instant.MAX)

    fun revoke(userId: String) = links.unlink(userId)

    /** For the scheduled job: one user failing never stops the rest. */
    fun refreshExpiring(): RefreshSummaryResponse {
        val ids = links.expiringUserIds(properties.refreshWindow)
        var failed = 0
        var needsRelink = 0
        for (id in ids) {
            try {
                links.accessToken(id, Instant.now().plus(properties.refreshWindow))
            } catch (e: RelinkRequiredException) {
                needsRelink++
            } catch (e: Exception) {
                failed++
                logger.warn("Refreshing the token of user={} failed: {}", id, e.message)
            }
        }
        logger.info("Token refresh run: checked={} failed={} needsRelink={}", ids.size, failed, needsRelink)
        return RefreshSummaryResponse(ids.size, failed, needsRelink)
    }

    private companion object {
        val EXPIRY_MARGIN: Duration = Duration.ofMinutes(1)
    }
}
