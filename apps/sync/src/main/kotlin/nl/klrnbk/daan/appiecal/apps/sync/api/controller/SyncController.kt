package nl.klrnbk.daan.appiecal.apps.sync.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.controller.docs.UpstreamUnavailableResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.controller.docs.UserBlockedResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.facade.SyncFacade
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.UserSyncResponse
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/sync")
@PreAuthorize(USE)
class SyncController(
    private val facade: SyncFacade,
) {
    @PostMapping("/manual")
    @Operation(
        summary = "Sync the caller's AH schedule to their calendar now",
        description = "Covers this week and the next three. Safe to repeat: events are replaced, never duplicated.",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UserBlockedResponse
    @UpstreamUnavailableResponse
    fun manual(authentication: Authentication): UserSyncResponse = facade.sync(authentication.name)

    @PostMapping("/force-calendar-sync")
    @Operation(
        summary = "Write the stored schedule to the caller's calendar again",
        description = "For when only the calendar is wrong, for example after it was emptied. AH is not asked, so it works while the AH login does not.",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UserBlockedResponse
    @UpstreamUnavailableResponse
    fun forceCalendarSync(authentication: Authentication): UserSyncResponse = facade.writeStored(authentication.name)

    @PostMapping("/users/{userId}")
    @PreAuthorize(SERVICE)
    @Operation(summary = "Sync one user's AH schedule to their calendar (service account only)")
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    @UserBlockedResponse
    @UpstreamUnavailableResponse
    fun user(
        @PathVariable userId: String,
    ): UserSyncResponse = facade.sync(userId)
}
