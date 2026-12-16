package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.ErrorResponseException

/**
 * This user cannot be synced until they do something: log in to AH, link a calendar. It is not a failure of ours,
 * so the scheduled sync skips the user quietly; a request about this user answers 409 with the `code`.
 */
class UserSyncBlockedException(
    val code: String,
    detail: String,
) : ErrorResponseException(
        HttpStatus.CONFLICT,
        ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, detail).apply {
            title = "The user cannot be synced yet"
            setProperty("code", code)
        },
        null,
    ) {
    companion object {
        const val CALENDAR_NOT_LINKED = "calendar-not-linked"

        /** A calendar is linked but no calendar is selected, or the stored credentials cannot be read. */
        const val CALENDAR_NOT_READY = "calendar-not-ready"

        /** The calendar server refused the credentials. */
        const val CALENDAR_REJECTED = "calendar-rejected"
    }
}
