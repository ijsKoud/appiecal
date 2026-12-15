package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.clients.CaldavClient
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.net.URI

/** Any server that speaks standard CalDAV (RFC 4791). */
@Service
class CaldavProvider(
    private val client: CaldavClient,
    private val ical: IcalService,
) : CalendarProvider {
    override val type = "caldav"

    override fun discover(request: LinkRequest): DiscoveredAccount {
        val baseUrl = request.baseUrl ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "baseUrl is required for CalDAV")
        val authScope = request.authScope ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "authScope is required for CalDAV")
        val principal = client.getPrincipal(baseUrl, authScope, request.authToken)
        return DiscoveredAccount(baseUrl, authScope, principal, client.getCalendarHomeSet(principal, authScope, request.authToken))
    }

    override fun calendarLocation(
        account: LinkedAccount,
        href: String,
    ) = URI(account.homeSetUrl).resolve(href).toString()

    override fun calendarHref(location: String) = URI(location).path

    override fun listCalendars(account: LinkedAccount) =
        client
            .getCalendarList(account.homeSetUrl, account.authScope, account.authToken)
            .map { CalendarListEntryResponse(it.first, it.second) }

    override fun putEvent(
        account: LinkedAccount,
        event: CreateEventRequest,
    ) {
        val calendar = ical.createEvent(event.eventId, event.title, event.description, event.location, event.startDate, event.endDate)
        client.putEvent(eventUrl(account, event.eventId), account.authScope, account.authToken, calendar.toString())
    }

    override fun deleteEvent(
        account: LinkedAccount,
        eventId: String,
    ) {
        client.deleteEvent(eventUrl(account, eventId), account.authScope, account.authToken)
    }

    private fun eventUrl(
        account: LinkedAccount,
        eventId: String,
    ): String {
        val calendarUrl =
            account.calendarUrl
                ?: throw ResponseStatusException(HttpStatus.CONFLICT, "No calendar selected; set one with /v1/calendar/set")
        if (!eventId.matches(EVENT_ID)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid event id")
        return "${calendarUrl.trimEnd('/')}/$eventId.ics"
    }

    private companion object {
        val EVENT_ID = Regex("[A-Za-z0-9_-]{1,100}")
    }
}
