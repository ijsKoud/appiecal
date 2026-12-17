package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.ErrorResponseException

/** The user has no usable AH login. The `code` tells the front-end to send the user through the login: it is passed on from the idp service. */
class EntraLoginRequiredException(
    code: String,
    detail: String,
) : ErrorResponseException(
        HttpStatus.CONFLICT,
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail).apply {
            title = "AH login required"
            setProperty("code", code)
        },
        null,
    ) {
    companion object {
        /** Entra rejected the stored login. */
        const val RELINK_REQUIRED = "entra-relink-required"

        /** The user never logged in. */
        const val NOT_LINKED = "entra-not-linked"
    }
}
