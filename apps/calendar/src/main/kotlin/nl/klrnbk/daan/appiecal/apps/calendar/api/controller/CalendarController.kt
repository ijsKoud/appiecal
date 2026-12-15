package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import io.swagger.v3.oas.annotations.Operation
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.CalendarFacade
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/calendar")
@PreAuthorize(USE)
class CalendarController(
    private val facade: CalendarFacade,
) {
    @GetMapping("/list")
    @Operation(summary = "Calendars on the CalDAV server that accept events")
    fun list(authentication: Authentication): List<CalendarListEntryResponse> = facade.list(authentication.name)

    @PostMapping("/set")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(summary = "Select the calendar events are written to; no href clears it")
    fun set(
        authentication: Authentication,
        @RequestParam("href", required = false) href: String?,
    ) = facade.set(authentication.name, href)

    @GetMapping("/active", produces = ["text/plain"])
    @Operation(summary = "Path of the selected calendar")
    fun active(authentication: Authentication) = facade.active(authentication.name)
}
