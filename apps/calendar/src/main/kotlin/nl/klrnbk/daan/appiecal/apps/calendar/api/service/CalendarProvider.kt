package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest

/** One kind of calendar backend (CalDAV today). Facades only talk to this, so a new backend is one new class. */
interface CalendarProvider {
    /** The value of `provider` in a link request. */
    val type: String

    /** Checks the credentials work and finds where the user's calendars live. */
    fun discover(request: LinkRequest): DiscoveredAccount

    /** Calendars that accept events, as (name, href). */
    fun listCalendars(account: LinkedAccount): List<CalendarListEntryResponse>

    /** The value stored as the selected calendar, for a href from [listCalendars]. */
    fun calendarLocation(
        account: LinkedAccount,
        href: String,
    ): String

    /** The inverse of [calendarLocation]: the href to show for a stored selection. */
    fun calendarHref(location: String): String

    /** Creates the event, or replaces it when the event id exists. Needs a selected calendar. */
    fun putEvent(
        account: LinkedAccount,
        event: CreateEventRequest,
    )

    fun deleteEvent(
        account: LinkedAccount,
        eventId: String,
    )
}
