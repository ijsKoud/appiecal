package nl.klrnbk.daan.appiecal.apps.calendar.api

import io.swagger.v3.oas.annotations.Operation
import jakarta.validation.Valid
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.facade.CalendarFacade
import nl.klrnbk.daan.appiecal.apps.calendar.facade.CredentialsFacade
import nl.klrnbk.daan.appiecal.apps.calendar.facade.EventFacade
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

private const val USE = "hasAuthority('SCOPE_klrnbk:appiecal')"

// `authentication.name` is the token's subject: the app user id.
@RestController
@RequestMapping("/v1/credentials")
@PreAuthorize(USE)
class CredentialsController(
    private val facade: CredentialsFacade,
) {
    @PostMapping("/link")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Link the user to a CalDAV server", description = "Replaces an existing link.")
    fun link(
        authentication: Authentication,
        @Valid @RequestBody request: LinkRequest,
    ) = facade.link(authentication.name, request)

    @DeleteMapping("/unlink")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Remove the user's CalDAV credentials")
    fun unlink(authentication: Authentication) = facade.unlink(authentication.name)

    @GetMapping("/status", produces = ["text/plain"])
    @Operation(summary = "Whether the user is linked: `linked` or `not-linked`")
    fun status(authentication: Authentication) = facade.status(authentication.name)
}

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

@RestController
@RequestMapping("/v1/events")
// One expression: stacking @ServiceAccountOnly (itself a @PreAuthorize) on this class could replace the scope check.
@PreAuthorize("$USE and hasAuthority('SCOPE_goauthentik.io/service-account')")
class EventController(
    private val facade: EventFacade,
) {
    @PostMapping("/{userId}")
    @Operation(summary = "Write an event to the user's selected calendar (service account only)")
    fun create(
        @PathVariable userId: String,
        @Valid @RequestBody request: CreateEventRequest,
    ) = facade.create(userId, request)

    @DeleteMapping("/{userId}/delete")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete an event from the user's selected calendar (service account only)")
    fun delete(
        @PathVariable userId: String,
        @RequestParam("event-id") eventId: String,
    ) = facade.delete(userId, eventId)
}
