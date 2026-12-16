package nl.klrnbk.daan.appiecal.apps.sync.api.models.store

/** What an event says about the store a shift is at. */
data class StoreInformation(
    val id: String,
    /** How the store is called in the event title. */
    val name: String,
    val address: String,
)
