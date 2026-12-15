package nl.klrnbk.daan.appiecal.apps.calendar.api.models

import jakarta.validation.constraints.NotBlank

data class LinkRequest(
    /** Which calendar provider to link, such as `caldav`. */
    val provider: String = "caldav",
    /** CalDAV only: the server URL. */
    val baseUrl: String? = null,
    /** CalDAV only: the scheme of the Authorization header, such as `Basic` or `Bearer`. */
    val authScope: String? = null,
    /** The secret: a CalDAV credential, or a Google refresh token. */
    @field:NotBlank val authToken: String,
)
