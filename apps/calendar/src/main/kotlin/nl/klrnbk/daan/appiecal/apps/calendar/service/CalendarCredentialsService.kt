package nl.klrnbk.daan.appiecal.apps.calendar.service

import nl.klrnbk.daan.appiecal.apps.calendar.datasource.CalendarCredentials
import nl.klrnbk.daan.appiecal.apps.calendar.datasource.CalendarCredentialsRepository
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.EncryptionHelper
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.web.server.ResponseStatusException

/** Credentials with a readable token; never log or return this. */
data class DavCredentials(
    val authScope: String,
    val authToken: String,
    val homeSetUrl: String,
    val calendarUrl: String?,
)

@Service
class CalendarCredentialsService(
    private val repository: CalendarCredentialsRepository,
    private val encryption: EncryptionHelper,
) {
    /** Replaces an existing link of the user. */
    @Transactional
    fun save(
        userId: String,
        authScope: String,
        authToken: String,
        baseUrl: String,
        principalUrl: String,
        homeSetUrl: String,
    ) {
        val existing = repository.findByUserId(userId)
        repository.save(
            CalendarCredentials(
                id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                userId = userId,
                authScope = authScope,
                authToken = encryption.encrypt(authToken),
                baseUrl = baseUrl,
                principalUrl = principalUrl,
                calendarHomeSetUrl = homeSetUrl,
            ),
        )
    }

    @Transactional
    fun remove(userId: String) = repository.deleteByUserId(userId)

    fun isLinked(userId: String) = repository.findByUserId(userId) != null

    fun get(userId: String): DavCredentials {
        val row = repository.findByUserId(userId) ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "No CalDAV account is linked yet")
        val token =
            try {
                encryption.decrypt(row.authToken)
            } catch (e: Exception) {
                // Wrong key or damaged data: tell the user to link again, keep details out of the response.
                throw ResponseStatusException(HttpStatus.CONFLICT, "Stored CalDAV credentials cannot be read; link the account again", e)
            }
        return DavCredentials(row.authScope, token, row.calendarHomeSetUrl, row.calendarUrl)
    }

    @Transactional
    fun setCalendar(
        userId: String,
        calendarUrl: String?,
    ) {
        val row = repository.findByUserId(userId) ?: throw ResponseStatusException(HttpStatus.FORBIDDEN, "No CalDAV account is linked yet")
        repository.save(row.copy(calendarUrl = calendarUrl))
    }
}
