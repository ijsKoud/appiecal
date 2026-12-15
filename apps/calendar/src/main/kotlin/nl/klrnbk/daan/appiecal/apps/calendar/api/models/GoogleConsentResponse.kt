package nl.klrnbk.daan.appiecal.apps.calendar.api.models

data class GoogleConsentResponse(
    /** Open this in the user's browser; Google asks them to approve, then returns to the callback. */
    val url: String,
)
