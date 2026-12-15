package nl.klrnbk.daan.appiecal.apps.calendar.api.service

/** A linked calendar account with a readable token; never log or return this. */
data class LinkedAccount(
    val provider: String,
    val authScope: String,
    val authToken: String,
    val homeSetUrl: String,
    val calendarUrl: String?,
)
