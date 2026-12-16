package nl.klrnbk.daan.appiecal.apps.schedule.api.facade

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.ShiftResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.SyncResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.AhScheduleService
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.IdpService
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.ShiftService
import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.daan.appiecal.apps.schedule.util.requireWindow
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.OffsetDateTime

@Service
class SyncFacade(
    private val idp: IdpService,
    private val ah: AhScheduleService,
    private val shifts: ShiftService,
    private val properties: ScheduleProperties,
) {
    /** Fetches the user's schedule from AH and stores it. Nothing is stored when anything on the way fails. */
    fun sync(
        userId: String,
        from: OffsetDateTime,
        to: OffsetDateTime,
    ): SyncResponse {
        val start = from.toInstant()
        val end = to.toInstant()
        requireWindow(start, end, properties.maxWindow)

        // The fetch happens before the transaction, so no connection is held while AH answers.
        val fetched = ah.shifts(idp.accessToken(userId), start, end)
        val result =
            try {
                shifts.reconcile(userId, start, end, fetched)
            } catch (e: DataIntegrityViolationException) {
                // Another sync of the same user stored the same new shift first.
                throw ResponseStatusException(HttpStatus.CONFLICT, "Another sync of this user is running; try again", e)
            }
        return SyncResponse(result.shifts.map(ShiftResponse::from), result.created, result.updated, result.deleted)
    }
}
