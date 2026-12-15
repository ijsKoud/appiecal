package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import net.fortuna.ical4j.model.Calendar
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.clients.CaldavClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class CaldavService(
    private val client: CaldavClient,
) {
    fun discoverHomeSet(
        baseUrl: String,
        authScope: String,
        authToken: String,
    ): Pair<String, String> {
        val principal = client.getPrincipal(baseUrl, authScope, authToken)
        return principal to client.getCalendarHomeSet(principal, authScope, authToken)
    }

    fun getCalendarList(credentials: DavCredentials) =
        client
            .getCalendarList(credentials.homeSetUrl, credentials.authScope, credentials.authToken)
            .map { CalendarListEntryResponse(it.first, it.second) }

    fun putEvent(
        credentials: DavCredentials,
        eventId: String,
        calendar: Calendar,
    ) = client.putEvent(eventUrl(credentials, eventId), credentials.authScope, credentials.authToken, calendar.toString())

    fun deleteEvent(
        credentials: DavCredentials,
        eventId: String,
    ) = client.deleteEvent(eventUrl(credentials, eventId), credentials.authScope, credentials.authToken)

    private fun eventUrl(
        credentials: DavCredentials,
        eventId: String,
    ): String {
        val calendarUrl =
            credentials.calendarUrl
                ?: throw ResponseStatusException(HttpStatus.CONFLICT, "No calendar selected; set one with /v1/calendar/set")
        if (!eventId.matches(EVENT_ID)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid event id")
        return "${calendarUrl.trimEnd('/')}/$eventId.ics"
    }

    private companion object {
        val EVENT_ID = Regex("[A-Za-z0-9_-]{1,100}")
    }
}
