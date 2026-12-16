package nl.klrnbk.daan.appiecal.apps.sync.api.models.sync

/** What syncing one user did to their calendar. */
data class UserSyncResult(
    /** Events written (created or replaced). */
    val written: Int,
    /** Events removed. */
    val removed: Int,
)
