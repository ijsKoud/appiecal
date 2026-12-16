package nl.klrnbk.daan.appiecal.apps.idp.config

import org.springframework.boot.context.properties.ConfigurationProperties

/** The AH login through Azure Entra. The client is a public client (no secret). */
@ConfigurationProperties("appiecal.idp.entra")
data class EntraProperties(
    /** AH's login page; the user's browser is sent here. */
    val loginUrl: String,
    /** Base url of Entra's token endpoint host. */
    val authorityUrl: String,
    val tenantId: String,
    val clientId: String,
    val scopes: String,
    /** Where the login page sends the browser with the code. Must match what the client is registered with. */
    val redirectUri: String,
    val prompt: String = "login",
    val responseMode: String = "query",
    val responseType: String = "code",
)
