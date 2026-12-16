package nl.klrnbk.daan.appiecal.apps.idp.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.ExampleObject
import io.swagger.v3.oas.annotations.responses.ApiResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.controller.docs.EntraUnavailableResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.controller.docs.NotLinkedResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.controller.docs.RelinkRequiredResponse
import nl.klrnbk.daan.appiecal.apps.idp.api.facade.TokenFacade
import nl.klrnbk.daan.appiecal.apps.idp.api.models.responses.RefreshSummaryResponse
import org.springframework.http.HttpStatus
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.ResponseStatus
import org.springframework.web.bind.annotation.RestController

private const val TOKEN_EXAMPLE = "xxx.yyy.zzz"

@RestController
@RequestMapping("/v1/token")
@PreAuthorize(USE)
class TokenController(
    private val facade: TokenFacade,
) {
    @GetMapping("/access-token/me", produces = ["text/plain"])
    @Operation(summary = "A usable AH access token for the user, refreshed first when it is about to expire")
    @ApiResponse(responseCode = "200", content = [Content(mediaType = "text/plain", examples = [ExampleObject(value = TOKEN_EXAMPLE)])])
    @NotLinkedResponse
    @RelinkRequiredResponse
    @EntraUnavailableResponse
    fun me(authentication: Authentication) = facade.accessToken(authentication.name)

    @PostMapping("/force-refresh-token", produces = ["text/plain"])
    @Operation(summary = "Refresh the user's AH access token now, even when it has not expired")
    @ApiResponse(responseCode = "200", content = [Content(mediaType = "text/plain", examples = [ExampleObject(value = TOKEN_EXAMPLE)])])
    @NotLinkedResponse
    @RelinkRequiredResponse
    @EntraUnavailableResponse
    fun forceRefresh(authentication: Authentication) = facade.forceRefresh(authentication.name)

    @DeleteMapping("/revoke-tokens")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Delete the user's stored tokens, which unlinks the AH login")
    @ApiResponse(responseCode = "204", description = "Removed")
    @NotLinkedResponse
    fun revoke(authentication: Authentication) = facade.revoke(authentication.name)

    @GetMapping("/access-token/{userId}", produces = ["text/plain"])
    @PreAuthorize(SERVICE)
    @Operation(summary = "A usable AH access token for any user (service account only)")
    @ApiResponse(responseCode = "200", content = [Content(mediaType = "text/plain", examples = [ExampleObject(value = TOKEN_EXAMPLE)])])
    @NotLinkedResponse
    @RelinkRequiredResponse
    @EntraUnavailableResponse
    fun forUser(
        @PathVariable userId: String,
    ) = facade.accessToken(userId)

    @PostMapping("/refresh-expiring")
    @PreAuthorize(SERVICE)
    @Operation(
        summary = "Refresh every token that is about to expire (service account only)",
        description = "Meant for a scheduled job, e.g. a Kubernetes CronJob every 10 minutes. Safe to run twice.",
    )
    @ApiResponse(responseCode = "200", useReturnTypeSchema = true)
    fun refreshExpiring(): RefreshSummaryResponse = facade.refreshExpiring()
}
