package nl.klrnbk.daan.appiecal.apps.schedule.api.facade

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.ScheduleResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.ShiftResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.ShiftService
import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.daan.appiecal.apps.schedule.util.requireWindow
import org.springframework.stereotype.Service
import java.time.OffsetDateTime

@Service
class ScheduleFacade(
    private val shifts: ShiftService,
    private val properties: ScheduleProperties,
) {
    /** The shifts stored by the last sync; nothing is fetched from AH. */
    fun get(
        userId: String,
        from: OffsetDateTime,
        to: OffsetDateTime,
    ): ScheduleResponse {
        requireWindow(from.toInstant(), to.toInstant(), properties.maxWindow)
        return ScheduleResponse(shifts.find(userId, from.toInstant(), to.toInstant()).map(ShiftResponse::from))
    }
}
