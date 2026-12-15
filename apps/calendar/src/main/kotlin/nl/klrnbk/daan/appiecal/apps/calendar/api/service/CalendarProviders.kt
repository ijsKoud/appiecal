package nl.klrnbk.daan.appiecal.apps.calendar.api.service

import org.springframework.http.HttpStatus
import org.springframework.stereotype.Service
import org.springframework.web.server.ResponseStatusException

/** Finds the provider for a link by its `type`. */
@Service
class CalendarProviders(
    providers: List<CalendarProvider>,
) {
    private val byType = providers.associateBy { it.type }

    fun get(type: String): CalendarProvider =
        byType[type] ?: throw ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown provider; use one of ${byType.keys.sorted()}")
}
