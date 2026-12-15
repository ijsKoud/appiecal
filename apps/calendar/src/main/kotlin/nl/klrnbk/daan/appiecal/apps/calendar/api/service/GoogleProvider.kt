package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.GoogleCalendarClient
import nl.klrnbk.daan.appiecal.apps.calendar.helpers.requireValidEventId
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.time.format.DateTimeFormatter

/** Google Calendar through its REST API. `authToken` of a link is the user's refresh token. */
@Service
@ConditionalOnExpression("!'\${appiecal.calendar.google.client-id:}'.isEmpty()")
class GoogleProvider(
    private val client: GoogleCalendarClient,
) : CalendarProvider {
    override val type = "google"

    override fun discover(request: LinkRequest): DiscoveredAccount {
        // Listing calendars proves the refresh token works and the scopes were granted.
        client.calendars(client.accessToken(request.authToken))
        // shortcut: the CalDAV-shaped columns (base, principal, home set) hold the API URL; make them nullable if more non-CalDAV providers arrive.
        return DiscoveredAccount(API, "refresh-token", API, API)
    }

    override fun listCalendars(account: LinkedAccount) =
        client.calendars(client.accessToken(account.authToken)).map { CalendarListEntryResponse(it.first, it.second) }

    override fun calendarLocation(
        account: LinkedAccount,
        href: String,
    ) = href

    override fun calendarHref(location: String) = location

    override fun putEvent(
        account: LinkedAccount,
        event: CreateEventRequest,
    ) {
        val calendarId = selected(account)
        val googleId = googleEventId(event.eventId)
        val body = eventBody(googleId, event)
        val token = client.accessToken(account.authToken)
        // Insert first; if the id exists (also for a deleted event, which Google keeps as cancelled) replace it.
        if (client.insertEvent(token, calendarId, body).status == 409) client.updateEvent(token, calendarId, googleId, body)
    }

    override fun deleteEvent(
        account: LinkedAccount,
        eventId: String,
    ) {
        val calendarId = selected(account)
        val googleId = googleEventId(eventId)
        client.deleteEvent(client.accessToken(account.authToken), calendarId, googleId)
    }

    private fun selected(account: LinkedAccount) =
        account.calendarUrl ?: throw ResponseStatusException(HttpStatus.CONFLICT, "No calendar selected; set one with /v1/calendar/set")

    private fun eventBody(
        googleId: String,
        event: CreateEventRequest,
    ): Map<String, Any> =
        mapOf(
            "id" to googleId,
            "status" to "confirmed", // brings back an event that was deleted earlier
            "summary" to event.title,
            "description" to event.description,
            "location" to event.location,
            "start" to mapOf("dateTime" to event.startDate.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)),
            "end" to mapOf("dateTime" to event.endDate.format(DateTimeFormatter.ISO_OFFSET_DATE_TIME)),
        )

    companion object {
        const val API = "https://www.googleapis.com/calendar/v3"
        private const val ALPHABET = "0123456789abcdefghijklmnopqrstuv"

        /**
         * Google event ids must be lowercase base32hex, at least 5 characters. We encode our id so any valid id maps to
         * exactly one Google id (and back); the prefix keeps short ids above the minimum length.
         */
        fun googleEventId(eventId: String): String {
            var bits = 0
            var value = 0
            val out = StringBuilder("appiecal")
            for (byte in requireValidEventId(eventId).toByteArray()) {
                value = (value shl 8) or (byte.toInt() and 0xff)
                bits += 8
                while (bits >= 5) {
                    out.append(ALPHABET[(value shr (bits - 5)) and 31])
                    bits -= 5
                }
                value = value and ((1 shl bits) - 1)
            }
            if (bits > 0) out.append(ALPHABET[(value shl (5 - bits)) and 31])
            return out.toString()
        }
    }
}
