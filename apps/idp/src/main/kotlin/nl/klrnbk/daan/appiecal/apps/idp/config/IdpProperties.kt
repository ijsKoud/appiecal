package nl.klrnbk.daan.appiecal.apps.idp.config

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties("appiecal.idp")
data class IdpProperties(
    /** Base64 of 32 random bytes; encrypts the stored Entra tokens. */
    val encryptionKey: String,
)
