package nl.klrnbk.daan.appiecal.apps.calendar.api.facade

import nl.klrnbk.daan.appiecal.apps.calendar.api.models.CreateEventRequest
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarProviders
import nl.klrnbk.daan.appiecal.apps.calendar.api.service.CalendarCredentialsService
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service

@Service
class EventFacade(
    private val credentials: CalendarCredentialsService,
    private val providers: CalendarProviders,
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    fun create(
        userId: String,
        request: CreateEventRequest,
    ): String {
        val account = credentials.get(userId)
        providers.get(account.provider).putEvent(account, request)
        logger.info("Created event for user={}; eventId={}", userId, request.eventId)
        return request.eventId
    }

    fun delete(
        userId: String,
        eventId: String,
    ) {
        val account = credentials.get(userId)
        providers.get(account.provider).deleteEvent(account, eventId)
        logger.info("Deleted event for user={}; eventId={}", userId, eventId)
    }
}
