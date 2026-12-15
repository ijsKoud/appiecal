package nl.klrnbk.daan.appiecal.apps.calendar.api.models

import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.Pattern
import java.time.ZonedDateTime

data class LinkRequest(
    @field:NotBlank val baseUrl: String,
    /** The scheme of the CalDAV Authorization header, such as `Basic` or `Bearer`. */
    @field:NotBlank val authScope: String,
    @field:NotBlank val authToken: String,
)

data class CalendarListEntryResponse(
    val name: String,
    val href: String,
)

data class CreateEventRequest(
    // Becomes the file name `<eventId>.ics`, so no path characters.
    @field:Pattern(regexp = "[A-Za-z0-9_-]{1,100}") val eventId: String,
    val title: String,
    val description: String,
    val location: String,
    val startDate: ZonedDateTime,
    val endDate: ZonedDateTime,
)
