package nl.klrnbk.daan.appiecal.apps.idp.api.service

import nl.klrnbk.daan.appiecal.apps.idp.config.EntraProperties
import org.springframework.stereotype.Service
import org.springframework.web.util.UriComponentsBuilder

@Service
class EntraLoginService(
    private val properties: EntraProperties,
) {
    /** AH's login page, set up for our Entra client. The user logs in there and is sent to the redirect uri with a code. */
    fun loginUrl(): String =
        UriComponentsBuilder
            .fromUriString(properties.loginUrl)
            .queryParam("client_id", properties.clientId)
            .queryParam("tenant_id", properties.tenantId)
            .queryParam("scope", properties.scopes)
            .queryParam("redirect_uri", properties.redirectUri)
            .queryParam("response_mode", properties.responseMode)
            .queryParam("response_type", properties.responseType)
            .queryParam("prompt", properties.prompt)
            .build()
            .encode()
            .toUriString()
}
