package nl.klrnbk.daan.appiecal.apps.calendar.api.facade

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.GoogleConsentResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.GoogleConsentService
import org.slf4j.LoggerFactory
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleConsentFacade(
    private val consent: GoogleConsentService,
    private val credentials: CredentialsFacade,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun authorize(userId: String) = GoogleConsentResponse(consent.consentUrl(userId))

    /** Finishes the flow after Google sent the browser back. True when the account is now linked; never throws, the caller is a browser. */
    fun callback(
        code: String?,
        state: String?,
        error: String?,
    ): Boolean {
        if (error != null || code == null || state == null) {
            logger.info("Google consent was not completed; error={}", error)
            return false
        }
        return try {
            val userId = consent.userFromState(state)
            // Linking checks the token works, same as a manual link.
            credentials.link(userId, LinkRequest("google", authToken = consent.refreshTokenFor(code)))
            logger.info("Google consent completed for user={}", userId)
            true
        } catch (e: ResponseStatusException) {
            logger.warn("Google consent failed: {}", e.reason)
            false
        }
    }
}
