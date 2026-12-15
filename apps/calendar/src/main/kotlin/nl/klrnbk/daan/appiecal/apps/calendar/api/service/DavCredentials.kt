package nl.klrnbk.daan.appiecal.apps.calendar.api.service

/** Credentials with a readable token; never log or return this. */
data class DavCredentials(
    val provider: String,
    val authScope: String,
    val authToken: String,
    val homeSetUrl: String,
    val calendarUrl: String?,
)
