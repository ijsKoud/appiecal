package nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models

import java.time.Instant

/** An event for the calendar service to write. Writing the same [eventId] again replaces it. */
data class CalendarEventRequest(
    val eventId: String,
    val title: String,
    val description: String,
    val location: String,
    val startDate: Instant,
    val endDate: Instant,
)
