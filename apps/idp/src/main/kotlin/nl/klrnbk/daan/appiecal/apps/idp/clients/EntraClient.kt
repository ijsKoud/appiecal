package nl.klrnbk.daan.appiecal.apps.idp.clients

import nl.klrnbk.daan.appiecal.apps.idp.clients.models.EntraErrorResponse
import nl.klrnbk.daan.appiecal.apps.idp.clients.models.EntraTokenResponse
import nl.klrnbk.daan.appiecal.apps.idp.config.EntraProperties
import org.springframework.http.MediaType
import org.springframework.stereotype.Component
import org.springframework.util.LinkedMultiValueMap
import org.springframework.web.client.ResourceAccessException
import org.springframework.web.client.RestClient

/** Entra's OAuth token endpoint for AH's public client. */
@Component
class EntraClient(
    builder: RestClient.Builder,
    private val properties: EntraProperties,
) {
    private val client = builder.baseUrl(properties.authorityUrl).build()

    fun exchangeCode(code: String): EntraTokenResponse =
        token("grant_type" to "authorization_code", "code" to code, "redirect_uri" to properties.redirectUri)

    fun refresh(refreshToken: String): EntraTokenResponse = token("grant_type" to "refresh_token", "refresh_token" to refreshToken)

    /** [EntraRejectedException] for a 4xx; [EntraUnavailableException] when Entra is down, after one retry. */
    private fun token(vararg fields: Pair<String, String>): EntraTokenResponse {
        val form =
            LinkedMultiValueMap<String, String>().apply {
                add("client_id", properties.clientId)
                add("scope", properties.scopes)
                fields.forEach { (key, value) -> add(key, value) }
            }
        var failure: EntraUnavailableException? = null
        repeat(ATTEMPTS) {
            try {
                return post(form)
            } catch (e: EntraUnavailableException) {
                failure = e
            }
        }
        throw failure!!
    }

    private fun post(form: LinkedMultiValueMap<String, String>): EntraTokenResponse =
        try {
            client
                .post()
                .uri("/{tenant}/oauth2/v2.0/token", properties.tenantId)
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .accept(MediaType.APPLICATION_JSON)
                .body(form)
                .exchange { _, response ->
                    when {
                        response.statusCode.is2xxSuccessful ->
                            response.bodyTo(EntraTokenResponse::class.java) ?: throw EntraUnavailableException("Entra sent an empty answer")
                        response.statusCode.is4xxClientError -> {
                            val error = runCatching { response.bodyTo(EntraErrorResponse::class.java) }.getOrNull()
                            throw EntraRejectedException(error?.error ?: "http_${response.statusCode.value()}", error?.description)
                        }
                        else -> throw EntraUnavailableException("Entra answered ${response.statusCode.value()}")
                    }
                }!!
        } catch (e: ResourceAccessException) {
            throw EntraUnavailableException("Entra cannot be reached", e)
        }

    private companion object {
        const val ATTEMPTS = 2
    }
}
