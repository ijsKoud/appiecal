package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import io.swagger.v3.oas.annotations.Operation
import jakarta.validation.Valid
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.EventFacade
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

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
