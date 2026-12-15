package nl.klrnbk.daan.appiecal.apps.calendar.api.models

import jakarta.validation.constraints.Pattern
import java.time.ZonedDateTime

data class CreateEventRequest(
    // Becomes the file name `<eventId>.ics`, so no path characters.
    @field:Pattern(regexp = "[A-Za-z0-9_-]{1,100}") val eventId: String,
    val title: String,
    val description: String,
    val location: String,
    val startDate: ZonedDateTime,
    val endDate: ZonedDateTime,
)
