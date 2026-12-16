package nl.klrnbk.daan.appiecal.apps.schedule.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.InvalidPeriodResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.LoginRequiredResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.controller.docs.UpstreamUnavailableResponse
import nl.klrnbk.daan.appiecal.apps.schedule.api.facade.RawRequestFacade
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhShift
import org.springframework.format.annotation.DateTimeFormat
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import java.time.OffsetDateTime

/** For exploring what AH sends, with the caller's own AH login. Nothing is stored. */
@RestController
@RequestMapping("/v1/raw-request")
@PreAuthorize(USE)
class RawRequestController(
    private val facade: RawRequestFacade,
) {
    @PostMapping("/raw-schedule")
    @Operation(summary = "The caller's shifts exactly as AH sends them (times are AH local time)")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @InvalidPeriodResponse
    @LoginRequiredResponse
    @UpstreamUnavailableResponse
    fun raw(
        @Parameter(description = "Start of the period, with offset (a `+` must be sent as `%2B`)", example = "2026-12-14T00:00:00+01:00")
        @RequestParam("start-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startDate: OffsetDateTime,
        @Parameter(description = "End of the period", example = "2026-12-21T00:00:00+01:00")
        @RequestParam("end-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endDate: OffsetDateTime,
    ): List<AhShift> = facade.raw(startDate, endDate)

    @PostMapping("/formatted-schedule")
    @Operation(summary = "The caller's shifts as the sync would read them, with activities and departments")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @InvalidPeriodResponse
    @LoginRequiredResponse
    @UpstreamUnavailableResponse
    fun formatted(
        @Parameter(description = "Start of the period, with offset", example = "2026-12-14T00:00:00+01:00")
        @RequestParam("start-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) startDate: OffsetDateTime,
        @Parameter(description = "End of the period", example = "2026-12-21T00:00:00+01:00")
        @RequestParam("end-date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) endDate: OffsetDateTime,
    ): List<FetchedShift> = facade.formatted(startDate, endDate)
}
