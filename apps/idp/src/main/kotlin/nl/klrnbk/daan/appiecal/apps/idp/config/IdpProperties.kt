package nl.klrnbk.daan.appiecal.apps.idp.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("appiecal.idp")
data class IdpProperties(
    /** Base64 of 32 random bytes; encrypts the stored Entra tokens. */
    val encryptionKey: String,
    /** The refresh job renews every token that expires within this time. Twice the interval it runs at, so one missed run costs nothing. */
    val refreshWindow: Duration = Duration.ofMinutes(20),
)
