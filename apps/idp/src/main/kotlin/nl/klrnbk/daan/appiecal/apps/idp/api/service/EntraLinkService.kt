package nl.klrnbk.daan.appiecal.apps.idp.api.service

import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraClient
import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraRejectedException
import nl.klrnbk.daan.appiecal.apps.idp.clients.EntraUnavailableException
import nl.klrnbk.daan.appiecal.apps.idp.clients.models.EntraTokenResponse
import nl.klrnbk.daan.appiecal.apps.idp.datasource.EntraLink
import nl.klrnbk.daan.appiecal.apps.idp.datasource.EntraLinkRepository
import nl.klrnbk.daan.appiecal.apps.idp.datasource.LinkState
import nl.klrnbk.daan.appiecal.apps.idp.helpers.EncryptionHelper
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException
import java.time.Clock
import java.time.Duration
import java.time.Instant

/** Keeps the users' Entra tokens: stores them encrypted and refreshes them, one user at a time under a row lock. */
@Service
class EntraLinkService(
    private val repository: EntraLinkRepository,
    private val encryption: EncryptionHelper,
    private val entra: EntraClient,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Trades the login code for tokens and stores them; replaces an existing link of the user. */
    @Transactional
    fun link(
        userId: String,
        code: String,
    ) {
        val token =
            try {
                entra.exchangeCode(code)
            } catch (e: EntraRejectedException) {
                throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Entra did not accept this login code; start the login again", e)
            } catch (e: EntraUnavailableException) {
                throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Entra cannot be reached right now; try again later", e)
            }
        if (token.refreshToken == null) throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "Entra sent no refresh token")
        val link = repository.findForUpdate(userId) ?: EntraLink(userId, "", "", clock.instant())
        store(link, token)
        repository.save(link)
        logger.info("Linked Entra login of user={}", userId)
    }

    @Transactional
    fun unlink(userId: String) {
        if (!repository.existsById(userId)) throw notLinked()
        repository.deleteById(userId)
        logger.info("Unlinked Entra login of user={}", userId)
    }

    fun find(userId: String): EntraLink? = repository.findById(userId).orElse(null)

    /**
     * The user's access token, refreshed first when it expires before [refreshIfExpiresBefore].
     * The link is read again under the lock, so a refresh that just finished elsewhere is not repeated.
     * Failures are recorded on the link, so they are kept although the exception is thrown.
     */
    @Transactional(noRollbackFor = [RelinkRequiredException::class, ResponseStatusException::class])
    fun accessToken(
        userId: String,
        refreshIfExpiresBefore: Instant,
    ): String {
        val link = repository.findForUpdate(userId) ?: throw notLinked()
        if (link.state == LinkState.NEEDS_RELINK) throw RelinkRequiredException(link.lastError ?: "Log in again")
        if (link.expiresAt.isAfter(refreshIfExpiresBefore)) return decrypt(link.accessToken)

        val failure =
            try {
                store(link, entra.refresh(decrypt(link.refreshToken)))
                return decrypt(link.accessToken)
            } catch (e: EntraRejectedException) {
                e
            } catch (e: EntraUnavailableException) {
                e
            }

        link.lastError = failure.message
        if (failure is EntraRejectedException && failure.needsLogin) {
            link.state = LinkState.NEEDS_RELINK
            logger.warn("Entra login of user={} no longer works: {}", userId, failure.message)
            throw RelinkRequiredException("Entra no longer accepts the stored login; log in again")
        }
        link.state = LinkState.DEGRADED
        logger.warn("Could not refresh the Entra token of user={}: {}", userId, failure.message)
        // A token that is only close to expiry can still be used until it really expires.
        if (link.expiresAt.isAfter(clock.instant())) return decrypt(link.accessToken)
        throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Could not refresh the Entra token; try again later")
    }

    /** Users whose token expires within [window] and that can still be refreshed. */
    fun expiringUserIds(window: Duration): List<String> =
        repository.findByStateNotAndExpiresAtBefore(LinkState.NEEDS_RELINK, clock.instant().plus(window)).map { it.userId }

    private fun store(
        link: EntraLink,
        token: EntraTokenResponse,
    ) {
        val now = clock.instant()
        link.accessToken = encryption.encrypt(token.accessToken)
        token.refreshToken?.let { link.refreshToken = encryption.encrypt(it) }
        link.expiresAt = now.plusSeconds(token.expiresIn)
        link.state = LinkState.LINKED
        link.lastError = null
        link.lastRefreshedAt = now
    }

    // Wrong key or damaged data: a new login replaces it.
    private fun decrypt(encrypted: String) =
        try {
            encryption.decrypt(encrypted)
        } catch (e: Exception) {
            throw RelinkRequiredException("Stored Entra tokens cannot be read; log in again")
        }

    private fun notLinked() = ResponseStatusException(HttpStatus.NOT_FOUND, "No Entra login is linked to this user")
}
