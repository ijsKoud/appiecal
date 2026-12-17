package nl.klrnbk.daan.appiecal.apps.schedule.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("appiecal.schedule")
data class ScheduleProperties(
    /** The idp service, which hands out the user's AH access token. */
    val idpUrl: String,
    /** AH's GraphQL gateway. */
    val ahUrl: String = "https://api-external.ah.technology",
    /** The longest period one request may ask for; every request goes to AH, so it is capped. */
    val maxWindow: Duration = Duration.ofDays(92),
)
