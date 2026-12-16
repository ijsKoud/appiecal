package nl.klrnbk.daan.appiecal.apps.idp.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.facade.EntraFacade
import nl.klrnbk.daan.appiecal.apps.idp.api.models.responses.LinkStatusResponse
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
@RequestMapping("/v1/entra")
class EntraController(
    private val facade: EntraFacade,
) {
    // Public: it only builds a url.
    @GetMapping("/start", produces = ["text/plain"])
    @Operation(summary = "The AH login page to send the user to")
    @ApiResponse(
        responseCode = "200",
        content = [Content(mediaType = "text/plain", examples = [ExampleObject(value = "https://clp.ah.nl/central-login-page?client_id=...")])],
    )
    fun start() = facade.loginUrl()

    @PostMapping("/end")
    @PreAuthorize(USE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Link the user to their AH login with the code from the login redirect", description = "Replaces an existing link.")
    @ApiResponse(responseCode = "204", description = "Linked")
    @ApiResponse(responseCode = "400", description = "Entra did not accept the code; start the login again")
    fun end(
        authentication: Authentication,
        @RequestParam("code") code: String,
    ) = facade.link(authentication.name, code)

    @GetMapping("/status")
    @PreAuthorize(USE)
    @Operation(
        summary = "How the user's AH login is doing",
        description = "Poll this to know when to ask the user to log in again (`needs-relink`) or to show a temporary error (`degraded`).",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    fun status(authentication: Authentication): LinkStatusResponse = facade.status(authentication.name)
}
