package nl.klrnbk.daan.appiecal.apps.sync.config

import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties("appiecal.sync")
data class SyncProperties(
    /** Base url of the schedule service. */
    val scheduleUrl: String,
    /** Base url of the calendar service. */
    val calendarUrl: String,
    /** A sync covers this week (from Monday) and the weeks after it, so this many weeks in all. */
    val windowWeeks: Long = 4,
    val store: Store = Store(),
) {
    /** AH's public store information. The gateway looks at the headers, so they are settings: AH changes what it accepts. */
    data class Store(
        val url: String = "https://www.ah.nl",
        val userAgent: String = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:162.0) Gecko/20100101 Firefox/162.0",
        val clientVersion: String = "1.18.6",
        /** Stores hardly ever change, so what was fetched is reused for this long. */
        val cacheTtl: Duration = Duration.ofHours(24),
    )
}
