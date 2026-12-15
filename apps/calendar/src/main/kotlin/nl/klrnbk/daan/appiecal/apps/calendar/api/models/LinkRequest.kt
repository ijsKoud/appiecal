package nl.klrnbk.daan.appiecal.apps.calendar.api.models

import jakarta.validation.constraints.NotBlank

data class LinkRequest(
    /** Which calendar provider to link; only `caldav` exists for now. */
    val provider: String = "caldav",
    @field:NotBlank val baseUrl: String,
    /** The scheme of the CalDAV Authorization header, such as `Basic` or `Bearer`. */
    @field:NotBlank val authScope: String,
    @field:NotBlank val authToken: String,
)
