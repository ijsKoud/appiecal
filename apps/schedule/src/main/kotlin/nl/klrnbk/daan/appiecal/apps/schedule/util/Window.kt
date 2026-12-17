package nl.klrnbk.daan.appiecal.apps.schedule.util

import org.springframework.http.HttpStatus
import org.springframework.web.server.ResponseStatusException
import java.time.Duration
import java.time.Instant

/** A period must run forward and not be longer than [max]: every request for one goes to AH. */
fun requireWindow(
    from: Instant,
    to: Instant,
    max: Duration,
) {
    if (!to.isAfter(from)) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "end-date must be after start-date")
    if (Duration.between(from, to) > max) throw ResponseStatusException(HttpStatus.BAD_REQUEST, "The period may be at most ${max.toDays()} days")
}
