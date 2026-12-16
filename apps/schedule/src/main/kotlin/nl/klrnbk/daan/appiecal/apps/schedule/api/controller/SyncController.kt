package nl.klrnbk.daan.appiecal.apps.schedule.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.InvalidPeriodResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.LoginRequiredResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.UpstreamUnavailableResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.SyncFacade
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.SyncResponse
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

@RestController
@RequestMapping("/v1/sync")
@PreAuthorize(SERVICE)
class SyncController(
    private val facade: SyncFacade,
) {
    @PostMapping("/{userId}")
    @Operation(
        summary = "Fetch the user's schedule from AH and store it (service account only)",
        description = "Returns the whole schedule of the period and what changed. Safe to repeat. Nothing is stored when anything fails. A 409 is also answered when another sync of the same user is running; try again.",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @InvalidPeriodResponse
    @LoginRequiredResponse
    @UpstreamUnavailableResponse
    fun sync(
        @PathVariable userId: String,
        @Parameter(description = "Start of the period, with offset (a `+` must be sent as `%2B`)", example = "2026-12-14T00:00:00+01:00")
        @RequestParam("start-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startDate: OffsetDateTime,
        @Parameter(description = "End of the period", example = "2026-12-21T00:00:00+01:00")
        @RequestParam("end-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endDate: OffsetDateTime,
    ): SyncResponse = facade.sync(userId, startDate, endDate)
}
