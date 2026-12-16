package nl.klrnbk.daan.appiecal.apps.sync.providers.clients

import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleResponse
import nl.klrnbk.daan.appiecal.apps.sync.providers.clients.models.ScheduleSyncResponse
import org.springframework.beans.factory.annotation.Qualifier
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.stereotype.Component
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import tools.jackson.databind.JsonNode
import java.time.Instant

/** The schedule service, called with this service's own token. */
@Component
class ScheduleClient(
    @Qualifier("scheduleRestClient") private val client: RestClient,
) {
    /** Fetches the user's schedule from AH and stores it; see the schedule service. */
    fun sync(
        userId: String,
        from: Instant,
        to: Instant,
    ): ScheduleSyncResponse = call(HttpMethod.POST, "/v1/sync/{userId}", userId, from, to, ScheduleSyncResponse::class.java)

    /** The shifts stored by the last sync, without asking AH. */
    fun shifts(
        userId: String,
        from: Instant,
        to: Instant,
    ): ScheduleResponse = call(HttpMethod.GET, "/v1/schedule/{userId}", userId, from, to, ScheduleResponse::class.java)

    private fun <T : Any> call(
        method: HttpMethod,
        path: String,
        userId: String,
        from: Instant,
        to: Instant,
        type: Class<T>,
    ): T =
        upstream("schedule") {
            client
                .method(method)
                .uri("$path?start-date={from}&end-date={to}", userId, from.toString(), to.toString())
                .exchange { _, response ->
                    val status = response.statusCode.value()
                    when {
                        response.statusCode.is2xxSuccessful -> response.bodyTo(type) ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "The schedule service sent an empty answer")
                        status == 409 -> {
                            val problem = runCatching { response.bodyTo(JsonNode::class.java) }.getOrNull()
                            val code = problem?.get("code")?.asString()
                            // The schedule service passes on idp's reasons: the user has to log in to AH. Any other 409 is a clash with another sync.
                            if (code != null && code.startsWith("entra-")) {
                                throw UserSyncBlockedException(code, problem.get("detail")?.asString() ?: "The user has no working AH login")
                            }
                            throw ResponseStatusException(HttpStatus.CONFLICT, "The schedule service is busy with this user; try again")
                        }
                        response.statusCode.is5xxServerError && status != 502 -> throw Retryable("schedule answered $status")
                        else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "The schedule service answered $status")
                    }
                }!!
        }
}
