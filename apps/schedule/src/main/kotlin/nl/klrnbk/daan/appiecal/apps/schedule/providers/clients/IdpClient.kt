package nl.klrnbk.daan.appiecal.apps.schedule.providers.clients

import nl.klrnbk.daan.appiecal.apps.schedule.config.ScheduleProperties
import nl.klrnbk.security.UserTokenInterceptor
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient
import org.springframework.web.server.ResponseStatusException

/** The idp service. It is called with the token of whoever is calling us, so idp decides what that caller may fetch. */
@Component
class IdpClient(
    builder: RestClient.Builder,
    properties: ScheduleProperties,
) {
    private val client = builder.baseUrl(properties.idpUrl).requestInterceptor(UserTokenInterceptor()).build()

    /** The AH access token of any user; the caller must be a service account. */
    fun accessToken(userId: String): String = get("/v1/token/access-token/{userId}", userId)

    /** The AH access token of the user whose token we are handling. */
    fun myAccessToken(): String = get("/v1/token/access-token/me")

    private fun get(
        path: String,
        vararg variables: String,
    ): String =
        try {
            client
                .get()
                .uri(path, *variables)
                .accept(MediaType.TEXT_PLAIN)
                .exchange { _, response ->
                    val status = response.statusCode.value()
                    when {
                        response.statusCode.is2xxSuccessful ->
                            response.bodyTo(String::class.java)?.takeIf { it.isNotBlank() }
                                ?: throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "The idp service sent an empty token")
                        status == 404 -> throw EntraLoginRequiredException(EntraLoginRequiredException.NOT_LINKED, "The user has not logged in to AH yet")
                        status == 409 -> throw EntraLoginRequiredException(EntraLoginRequiredException.RELINK_REQUIRED, "The AH login of the user no longer works; log in again")
                        status == 503 -> throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The AH token could not be refreshed; try again later")
                        else -> throw ResponseStatusException(HttpStatus.BAD_GATEWAY, "The idp service answered $status")
                    }
                }!!
        } catch (e: ResourceAccessException) {
            throw ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "The idp service cannot be reached", e)
        }
}
