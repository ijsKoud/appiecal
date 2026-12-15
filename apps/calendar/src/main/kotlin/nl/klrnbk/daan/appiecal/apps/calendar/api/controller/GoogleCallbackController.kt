package nl.klrnbk.daan.appiecal.apps.calendar.api.controller

import io.swagger.v3.oas.annotations.Operation
import nl.klrnbk.daan.appiecal.apps.calendar.api.facade.GoogleConsentFacade
import org.springframework.beans.factory.annotation.Value
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController
import org.springframework.web.util.UriComponentsBuilder

/** Public on purpose: Google sends the browser here without a token. The signed `state` says who is linking. */
@RestController
@RequestMapping("/v1/credentials/google")
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleCallbackController(
    private val facade: GoogleConsentFacade,
    @Value("\${appiecal.calendar.google.return-url:}") private val returnUrl: String,
) {
    @GetMapping("/callback")
    @Operation(summary = "Where Google sends the browser after consent (not for direct use)")
    fun callback(
        @RequestParam(required = false) code: String?,
        @RequestParam(required = false) state: String?,
        @RequestParam(required = false) error: String?,
    ): ResponseEntity<String> {
        val linked = facade.callback(code, state, error)
        if (returnUrl.isBlank()) {
            return ResponseEntity.status(if (linked) HttpStatus.OK else HttpStatus.BAD_REQUEST)
                .body(if (linked) "Google Calendar is linked. You can close this tab." else "Linking Google Calendar failed. Close this tab and try again.")
        }
        val target = UriComponentsBuilder.fromUriString(returnUrl).queryParam("google", if (linked) "linked" else "error").build().toUri()
        return ResponseEntity.status(HttpStatus.FOUND).location(target).build()
    }
}
