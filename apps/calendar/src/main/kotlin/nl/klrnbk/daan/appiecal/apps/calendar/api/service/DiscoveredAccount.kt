package nl.klrnbk.daan.appiecal.apps.calendar.api.service

/** What a provider found when a user links; stored next to the credentials and handed back on every later call. */
data class DiscoveredAccount(
    val baseUrl: String,
    val authScope: String,
    val principalUrl: String,
    val homeSetUrl: String,
)
