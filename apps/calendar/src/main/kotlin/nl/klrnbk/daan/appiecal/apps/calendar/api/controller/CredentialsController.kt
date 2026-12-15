package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import io.swagger.v3.oas.annotations.Operation
import jakarta.validation.Valid
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.CredentialsFacade
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController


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
