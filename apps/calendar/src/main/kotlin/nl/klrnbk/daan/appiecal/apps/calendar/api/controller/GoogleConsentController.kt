package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import io.swagger.v3.oas.annotations.Operation
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.GoogleConsentFacade
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.GoogleConsentResponse
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/v1/credentials/google")
@PreAuthorize(USE)
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleConsentController(
    private val facade: GoogleConsentFacade,
) {
    @GetMapping("/authorize")
    @Operation(summary = "Start linking Google Calendar", description = "Returns the Google consent URL to open in the user's browser. Google then returns to the callback, which links the account.")
    fun authorize(authentication: Authentication): GoogleConsentResponse = facade.authorize(authentication.name)
}
