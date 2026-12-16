package nl.klrnbk.daan.appiecal.apps.calendar.helpers

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException

private val EVENT_ID = Regex("[A-Za-z0-9_-]{1,100}")

/** Event ids end up in URLs and file names, so only plain characters pass. */
fun requireValidEventId(eventId: String): String {
    if (!eventId.matches(EVENT_ID)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid event id")
    return eventId
}
