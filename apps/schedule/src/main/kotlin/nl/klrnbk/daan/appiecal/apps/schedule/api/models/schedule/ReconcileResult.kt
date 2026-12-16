package nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule

import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ShiftModel

/** What storing a fresh fetch changed. */
data class ReconcileResult(
    /** Every shift the user has in the period now. */
    val shifts: List<ShiftModel>,
    val created: Int,
    val updated: Int,
    /** Ids of shifts that were stored but are gone from AH. */
    val deleted: List<String>,
)
