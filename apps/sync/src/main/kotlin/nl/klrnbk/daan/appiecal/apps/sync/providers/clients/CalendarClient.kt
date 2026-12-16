package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.CalendarEventRequest
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException

/** The calendar service, called with this service's own token. */
@Component
class CalendarClient(
    @Qualifier("calendarRestClient") private val client: RestClient,
) {
    fun createEvent(
        userId: String,
        event: CalendarEventRequest,
    ) = call {
        client.post().uri("/v1/events/{userId}", userId).contentType(MediaType.APPLICATION_JSON).body(event)
    }

    /** Deleting an event that is not there is fine. */
    fun deleteEvent(
        userId: String,
        eventId: String,
    ) = call {
        client.delete().uri("/v1/events/{userId}/delete?event-id={eventId}", userId, eventId)
    }

    private fun call(request: () -> RestClient.RequestHeadersSpec<*>) {
        upstream("calendar") {
            request().exchange { _, response ->
                val status = response.statusCode.value()
                when {
                    response.statusCode.is2xxSuccessful -> Unit
                    status == 403 -> throw UserSyncBlockedException(UserSyncBlockedException.CALENDAR_NOT_LINKED, "The user has not linked a calendar")
                    status == 409 -> throw UserSyncBlockedException(UserSyncBlockedException.CALENDAR_NOT_READY, "The user's calendar link is not usable: no calendar selected, or the link must be made again")
                    status == 422 -> throw UserSyncBlockedException(UserSyncBlockedException.CALENDAR_REJECTED, "The calendar server rejected the user's credentials or the event")
                    response.statusCode.is5xxServerError && status != 502 -> throw Retryable("calendar answered $status")
                    else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "The calendar service answered $status")
                }
            }
        }
    }
}
