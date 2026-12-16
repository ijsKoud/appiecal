package nl.klrnbk.daan.appiecal.apps.sync.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.facade.SyncFacade
import nl.klrnbk.daan.appiecal.apps.sync.api.models.requests.AutomaticSyncRequest
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.AutomaticSyncResponse
import nl.klrnbk.daan.appiecal.apps.sync.api.models.responses.PeriodicSyncResponse
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/sync/automatic")
@PreAuthorize(USE)
class AutomaticSyncController(
    private val facade: SyncFacade,
) {
    @GetMapping
    @Operation(summary = "Whether the scheduled sync is on for the caller")
    fun status(authentication: Authentication): AutomaticSyncResponse = facade.isAutomatic(authentication.name)

    @PutMapping
    @Operation(summary = "Switch the scheduled sync on or off for the caller")
    fun set(
        authentication: Authentication,
        @RequestBody request: AutomaticSyncRequest,
    ): AutomaticSyncResponse = facade.setAutomatic(authentication.name, request.enabled)

    @PostMapping("/trigger")
    @PreAuthorize(SERVICE)
    @Operation(
        summary = "Sync everyone who switched the scheduled sync on (service account only)",
        description = "Called by the Kubernetes CronJob. Runs to the end and answers per user; one user failing never fails the call. Does not run twice at once on its own: the CronJob must not start a run while another is going.",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    fun trigger(): PeriodicSyncResponse = facade.periodic()
}
