package nl.klrnbk.daan.appiecal.apps.calendar.api.models

import jakarta.validation.constraints.NotBlank

data class LinkRequest(
    @field:NotBlank val baseUrl: String,
    /** The scheme of the CalDAV Authorization header, such as `Basic` or `Bearer`. */
    @field:NotBlank val authScope: String,
    @field:NotBlank val authToken: String,
)
