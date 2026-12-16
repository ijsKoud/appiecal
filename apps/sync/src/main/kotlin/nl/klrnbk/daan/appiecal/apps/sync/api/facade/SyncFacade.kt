package nl.klrnbk.daan.appiecal.apps.sync.api.facade

import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.AutomaticSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.PeriodicSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.PeriodicUserResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.UserSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.sync.UserSyncResult
import nl.klrnbk.daan.appiecal.apps.sync.api.service.AutomaticSyncService
import nl.klrnbk.daan.appiecal.apps.sync.api.service.UserSyncService
import nl.klrnbk.daan.appiecal.apps.sync.config.SyncProperties
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.UserSyncBlockedException
import nl.klrnbk.daan.appiecal.apps.sync.util.syncWindow
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Component
import org.springframework.web.ErrorResponseException
import java.time.Instant

@Component
class SyncFacade(
    private val users: UserSyncService,
    private val automatic: AutomaticSyncService,
    private val properties: SyncProperties,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    /** Fetches the user's schedule from AH and writes it to their calendar. */
    fun sync(userId: String): UserSyncResponse {
        val (from, to) = window()
        return users.sync(userId, from, to).toResponse()
    }

    /** Writes the schedule stored by the last sync to the calendar, for when only the calendar was wrong. */
    fun writeStored(userId: String): UserSyncResponse {
        val (from, to) = window()
        return users.write(userId, from, to).toResponse()
    }

    fun setAutomatic(
        userId: String,
        enabled: Boolean,
    ): AutomaticSyncResponse {
        automatic.set(userId, enabled)
        return AutomaticSyncResponse(enabled)
    }

    fun isAutomatic(userId: String) = AutomaticSyncResponse(automatic.isEnabled(userId))

    /** Syncs everyone who switched it on, one after the other. Whatever happens to one user, the next one still runs. */
    fun periodic(): PeriodicSyncResponse {
        val (from, to) = window()
        val results = automatic.enabledUserIds().map { userId -> periodic(userId, from, to) }
        val response =
            PeriodicSyncResponse(
                results.count { it.status == SYNCED },
                results.count { it.status == SKIPPED },
                results.count { it.status == FAILED },
                results,
            )
        logger.info("Scheduled sync done; synced={} skipped={} failed={}", response.synced, response.skipped, response.failed)
        return response
    }

    private fun periodic(
        userId: String,
        from: Instant,
        to: Instant,
    ): PeriodicUserResponse =
        try {
            val result = users.sync(userId, from, to)
            logger.info("Synced user={} written={} removed={}", userId, result.written, result.removed)
            PeriodicUserResponse(userId, SYNCED, written = result.written, removed = result.removed)
        } catch (e: UserSyncBlockedException) {
            // The user has to act (log in again, link a calendar); the front-end shows that, so it is not an error here.
            logger.info("Skipped user={}: {}", userId, e.code)
            PeriodicUserResponse(userId, SKIPPED, code = e.code)
        } catch (e: ErrorResponseException) {
            logger.warn("Sync failed for user={}: {}", userId, e.body.detail)
            PeriodicUserResponse(userId, FAILED, detail = e.body.detail)
        } catch (e: Exception) {
            logger.error("Sync failed unexpectedly for user={}", userId, e)
            PeriodicUserResponse(userId, FAILED, detail = "Unexpected error; see the logs")
        }

    private fun window() = syncWindow(Instant.now(), properties.windowWeeks)

    private fun UserSyncResult.toResponse() = UserSyncResponse(written, removed)

    private companion object {
        const val SYNCED = "synced"
        const val SKIPPED = "skipped"
        const val FAILED = "failed"
    }
}
