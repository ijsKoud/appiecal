package nl.klrnbk.daan.appiecal.apps.calendar.facade

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.LinkRequest
import nl.klrnbk.daan.appiecal.apps.calendar.service.CaldavService
import nl.klrnbk.daan.appiecal.apps.calendar.service.CalendarCredentialsService
import nl.klrnbk.daan.appiecal.apps.calendar.service.IcalService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException
import java.net.URI

@Service
class CredentialsFacade(
    private val credentials: CalendarCredentialsService,
    private val caldav: CaldavService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun link(
        userId: String,
        request: LinkRequest,
    ) {
        // Discovery doubles as the check that the credentials work.
        val (principal, homeSet) = caldav.discoverHomeSet(request.baseUrl, request.authScope, request.authToken)
        credentials.save(userId, request.authScope, request.authToken, request.baseUrl, principal, homeSet)
        logger.info("Linked CalDAV server to user={}; host={}", userId, URI(request.baseUrl).host)
    }

    fun unlink(userId: String) {
        credentials.remove(userId)
        logger.info("Unlinked CalDAV server from user={}", userId)
    }

    fun status(userId: String) = if (credentials.isLinked(userId)) "linked" else "not-linked"
}

@Service
class CalendarFacade(
    private val credentials: CalendarCredentialsService,
    private val caldav: CaldavService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list(userId: String): List<CalendarListEntryResponse> = caldav.getCalendarList(credentials.get(userId))

    /** The path of the selected calendar, such as `/calendars/work`. */
    fun active(userId: String): String =
        credentials.get(userId).calendarUrl?.let { URI(it).path }
            ?: throw ResponseStatusException(HttpStatus.NOT_FOUND, "No calendar selected")

    /** Selects a calendar by href, or clears the selection when href is null. */
    fun set(
        userId: String,
        href: String?,
    ) {
        val creds = credentials.get(userId)
        val url =
            href?.let {
                if (caldav.getCalendarList(creds).none { c -> c.href == href }) {
                    throw ResponseStatusException(HttpStatus.BAD_REQUEST, "That calendar does not exist on the CalDAV server")
                }
                URI(creds.homeSetUrl).resolve(href).toString()
            }
        credentials.setCalendar(userId, url)
        logger.info("Updated calendar for user={}; selected={}", userId, url != null)
    }
}

@Service
class EventFacade(
    private val credentials: CalendarCredentialsService,
    private val caldav: CaldavService,
    private val ical: IcalService,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun create(
        userId: String,
        request: CreateEventRequest,
    ): String {
        val calendar = ical.createEvent(request.eventId, request.title, request.description, request.location, request.startDate, request.endDate)
        caldav.putEvent(credentials.get(userId), request.eventId, calendar)
        logger.info("Created event for user={}; eventId={}", userId, request.eventId)
        return request.eventId
    }

    fun delete(
        userId: String,
        eventId: String,
    ) {
        caldav.deleteEvent(credentials.get(userId), eventId)
        logger.info("Deleted event for user={}; eventId={}", userId, eventId)
    }
}
