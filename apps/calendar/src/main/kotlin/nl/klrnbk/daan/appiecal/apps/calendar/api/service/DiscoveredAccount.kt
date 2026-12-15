package nl.klrnbk.daan.appiecal.apps.calendar.api.service

/** What a provider found when a user links: the URLs it needs later, stored next to the credentials. */
data class DiscoveredAccount(
    val principalUrl: String,
    val homeSetUrl: String,
)
