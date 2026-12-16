package nl.klrnbk.daan.appiecal.apps.idp.api.service

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.ErrorResponseException

/** The stored Entra login is dead; the user must log in again. Callers recognise it by the problem's `code`. */
class RelinkRequiredException(
    detail: String,
) : ErrorResponseException(
        HttpStatus.CONFLICT,
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail).apply {
            title = "Entra login must be renewed"
            setProperty("code", CODE)
        },
        null,
    ) {
    companion object {
        const val CODE = "entra-relink-required"
    }
}
