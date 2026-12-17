package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients

import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhActivitiesQuery
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhActivitiesResponse
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhActivity
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhGraphqlError
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhScheduleQuery
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhScheduleResponse
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhShift
import nl.klrnbk.daan.appiecal.apps.schedule.util.toAhString
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException
import java.time.Instant

/**
 * AH's GraphQL gateway. Trouble on AH's side is never the user's: an unreachable AH is a 503, an answer we cannot use a 502.
 * A server error is tried once more before giving up.
 */
@Component
class AhGraphqlClient(
    builder: RestClient.Builder,
    properties: ScheduleProperties,
) {
    private val client = builder.baseUrl(properties.ahUrl).build()

    fun shifts(
        token: String,
        from: Instant,
        to: Instant,
    ): List<AhShift> {
        val response = post(token, AhScheduleQuery(from.toAhString(), to.toAhString()), AhScheduleResponse::class.java)
        failOnErrors(response.errors, response.data == null)
        return response.data?.scheduleOverview?.shifts ?: emptyList()
    }

    fun activities(
        token: String,
        storeId: String,
        from: Instant,
        to: Instant,
    ): List<AhActivity> {
        val response = post(token, AhActivitiesQuery(storeId, from.toAhString(), to.toAhString()), AhActivitiesResponse::class.java)
        failOnErrors(response.errors, response.data == null)
        return response.data?.scheduleByFilter ?: emptyList()
    }

    // GraphQL reports errors inside a 200. Partial data with errors is still data we may not trust, so any error fails.
    private fun failOnErrors(
        errors: List<AhGraphqlError>?,
        noData: Boolean,
    ) {
        if (!errors.isNullOrEmpty() || noData) {
            throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH answered with an error: ${errors?.firstOrNull()?.message ?: "no data"}")
        }
    }

    private fun <T : Any> post(
        token: String,
        body: Any,
        type: Class<T>,
    ): T {
        repeat(ATTEMPTS - 1) {
            try {
                return once(token, body, type)
            } catch (_: Retryable) {
                // fall through to the next attempt
            }
        }
        try {
            return once(token, body, type)
        } catch (e: Retryable) {
            throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "AH cannot be reached right now; try again later", e)
        }
    }

    private fun <T : Any> once(
        token: String,
        body: Any,
        type: Class<T>,
    ): T =
        try {
            client
                .post()
                .uri("/stp/dex-graphql-prd")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .headers { it.setBearerAuth(token) }
                .body(body)
                .exchange { _, response ->
                    val status = response.statusCode.value()
                    when {
                        response.statusCode.is2xxSuccessful ->
                            response.bodyTo(type) ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH sent an empty answer")
                        response.statusCode.is5xxServerError -> throw Retryable()
                        status == 401 || status == 403 ->
                            throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH did not accept the access token")
                        else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "AH answered $status")
                    }
                }!!
        } catch (e: ResourceAccessException) {
            throw Retryable(e)
        }

    /** A failure that may pass; tried once more. */
    private class Retryable(
        cause: Throwable? = null,
    ) : RuntimeException(cause)

    private companion object {
        const val ATTEMPTS = 2
    }
}
