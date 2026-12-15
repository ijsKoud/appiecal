package nl.klrnbk.daan.appiecal.apps.calendar.api.facade

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CaldavService
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarCredentialsService
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.IcalService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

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
