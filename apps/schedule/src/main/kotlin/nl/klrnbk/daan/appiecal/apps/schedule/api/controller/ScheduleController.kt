package nl.klrnbk.daan.appiecal.apps.schedule.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.InvalidPeriodResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.ScheduleFacade
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses.ScheduleResponse
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

private const val DATE_EXAMPLE = "2026-12-14T00:00:00+01:00"

@RestController
@RequestMapping("/v1/schedule")
class ScheduleController(
    private val facade: ScheduleFacade,
) {
    @GetMapping("/me")
    @PreAuthorize(USE)
    @Operation(summary = "The user's shifts as stored by the last sync", description = "Nothing is fetched from AH here.")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @InvalidPeriodResponse
    fun me(
        authentication: Authentication,
        @Parameter(description = "Start of the period, with offset (a `+` must be sent as `%2B`)", example = DATE_EXAMPLE)
        @RequestParam("start-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startDate: OffsetDateTime,
        @Parameter(description = "End of the period", example = "2026-12-21T00:00:00+01:00")
        @RequestParam("end-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endDate: OffsetDateTime,
    ): ScheduleResponse = facade.get(authentication.name, startDate, endDate)

    @GetMapping("/{userId}")
    @PreAuthorize(SERVICE)
    @Operation(summary = "The stored shifts of any user (service account only)")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @InvalidPeriodResponse
    fun forUser(
        @PathVariable userId: String,
        @Parameter(description = "Start of the period, with offset", example = DATE_EXAMPLE)
        @RequestParam("start-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startDate: OffsetDateTime,
        @Parameter(description = "End of the period", example = "2026-12-21T00:00:00+01:00")
        @RequestParam("end-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endDate: OffsetDateTime,
    ): ScheduleResponse = facade.get(userId, startDate, endDate)
}
