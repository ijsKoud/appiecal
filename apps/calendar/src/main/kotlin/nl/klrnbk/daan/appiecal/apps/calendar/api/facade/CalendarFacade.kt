package nl.klrnbk.daan.appiecal.apps.calendar.api.facade

import java.net.URI
import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CalendarListEntryResponse
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarProviders
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarCredentialsService
import org.slf4j.LoggerFactory
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

@Service
class CalendarFacade(
    private val credentials: CalendarCredentialsService,
    private val providers: CalendarProviders,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun list(userId: String): List<CalendarListEntryResponse> = credentials.get(userId).let { providers.get(it.provider).listCalendars(it) }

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
                if (providers.get(creds.provider).listCalendars(creds).none { c -> c.href == href }) {
                    throw ResponseStatusException(HttpStatus.BAD_REQUEST, "That calendar does not exist on the calendar server")
                }
                URI(creds.homeSetUrl).resolve(href).toString()
            }
        credentials.setCalendar(userId, url)
        logger.info("Updated calendar for user={}; selected={}", userId, url != null)
    }
}
