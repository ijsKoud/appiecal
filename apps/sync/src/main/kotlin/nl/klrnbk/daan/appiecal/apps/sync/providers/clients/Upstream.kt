package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import org.springframework.http.HttpStatus
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.server.ResponseStatusException

/** A failure that may pass: a server error or no answer. */
class Retryable(
    message: String? = null,
    cause: Throwable? = null,
) : RuntimeException(message, cause)

/** Runs [call], once more when it fails with [Retryable] or cannot reach [service]; then the service counts as unavailable (503). */
fun <T> upstream(
    service: String,
    call: () -> T,
): T {
    var last: Exception? = null
    repeat(2) {
        try {
            return call()
        } catch (e: Retryable) {
            last = e
        } catch (e: ResourceAccessException) {
            last = e
        }
    }
    throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The $service service is not available; try again later", last)
}
