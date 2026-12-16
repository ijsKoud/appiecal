package nl.klrnbk.daan.appiecal.apps.schedule.api.facade

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.AhScheduleService
import nl.klrnbk.daan.appiecal.apps.schedule.api.service.IdpService
import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhShift
import nl.klrnbk.daan.appiecal.apps.schedule.util.requireWindow
import org.springframework.stereotype.Service
import java.time.OffsetDateTime

/** Looks at AH's schedule for the calling user without storing anything: for exploring what AH sends. */
@Service
class RawRequestFacade(
    private val idp: IdpService,
    private val ah: AhScheduleService,
    private val properties: ScheduleProperties,
) {
    fun raw(
        from: OffsetDateTime,
        to: OffsetDateTime,
    ): List<AhShift> {
        requireWindow(from.toInstant(), to.toInstant(), properties.maxWindow)
        return ah.rawShifts(idp.myAccessToken(), from.toInstant(), to.toInstant())
    }

    fun formatted(
        from: OffsetDateTime,
        to: OffsetDateTime,
    ): List<FetchedShift> {
        requireWindow(from.toInstant(), to.toInstant(), properties.maxWindow)
        return ah.shifts(idp.myAccessToken(), from.toInstant(), to.toInstant())
    }
}
