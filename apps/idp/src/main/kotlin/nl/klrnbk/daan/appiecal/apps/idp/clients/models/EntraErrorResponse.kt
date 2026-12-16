package nl.klrnbk.daan.appiecal.apps.idp.clients.models

import com.fasterxml.jackson.annotation.JsonProperty

/** Entra's answer to a request it rejected, e.g. `invalid_grant` for a refresh token that expired or was revoked. */
data class EntraErrorResponse(
    val error: String,
    @param:JsonProperty("error_description") val description: String? = null,
)
