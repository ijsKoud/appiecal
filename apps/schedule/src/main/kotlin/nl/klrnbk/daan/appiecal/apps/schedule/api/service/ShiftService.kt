package nl.klrnbk.daan.appiecal.apps.schedule.api.service

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedActivity
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ReconcileResult
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ActivityModel
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ShiftModel
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.repositories.ShiftRepository
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.Instant

@Service
class ShiftService(
    private val repository: ShiftRepository,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val logger = LoggerFactory.getLogger(javaClass)

    @Transactional(readOnly = true)
    fun find(
        userId: String,
        from: Instant,
        to: Instant,
    ): List<ShiftModel> = repository.findOverlapping(userId, from, to)

    /**
     * Makes the user's stored shifts in the period equal to [fetched]. A shift is told apart by its start and end:
     * the same times keep the same id (and so the same calendar event) while its details change in place;
     * a shift that moved is a removed one plus a new one.
     */
    @Transactional
    fun reconcile(
        userId: String,
        from: Instant,
        to: Instant,
        fetched: List<FetchedShift>,
    ): ReconcileResult {
        val now = clock.instant()
        val stored = repository.findOverlapping(userId, from, to).associateByTo(mutableMapOf()) { it.startDate to it.endDate }
        val unique = fetched.distinctBy { it.startDate to it.endDate }
        if (unique.size != fetched.size) logger.warn("AH sent {} shifts with the same times for user={}", fetched.size - unique.size, userId)

        var created = 0
        var updated = 0
        val current =
            unique.map { shift ->
                val existing = stored.remove(shift.startDate to shift.endDate)
                when {
                    existing == null -> {
                        created++
                        repository.save(newShift(userId, shift, now))
                    }
                    changed(existing, shift) -> {
                        updated++
                        update(existing, shift, now)
                        existing
                    }
                    else -> existing
                }
            }

        // What is left was not fetched: it is gone from AH.
        val deleted = stored.values.toList()
        repository.deleteAll(deleted)

        logger.info("Reconciled shifts of user={}: created={} updated={} deleted={}", userId, created, updated, deleted.size)
        return ReconcileResult(current, created, updated, deleted.map { it.id })
    }

    private fun newShift(
        userId: String,
        shift: FetchedShift,
        now: Instant,
    ) = ShiftModel(
        userId = userId,
        storeId = shift.storeId,
        startDate = shift.startDate,
        endDate = shift.endDate,
        departments = shift.departments,
        createdAt = now,
        updatedAt = now,
    ).also { model -> shift.activities.forEach { model.activities += activity(model, it, now) } }

    private fun update(
        model: ShiftModel,
        shift: FetchedShift,
        now: Instant,
    ) {
        model.storeId = shift.storeId
        model.departments = shift.departments
        model.updatedAt = now
        // Activities have no identity of their own, so they are replaced as a whole.
        model.activities.clear()
        shift.activities.forEach { model.activities += activity(model, it, now) }
    }

    private fun activity(
        shift: ShiftModel,
        fetched: FetchedActivity,
        now: Instant,
    ) = ActivityModel(
        shift = shift,
        description = fetched.description,
        startDate = fetched.startDate,
        endDate = fetched.endDate,
        department = fetched.department,
        timeCode = fetched.timeCode,
        paid = fetched.paid,
        createdAt = now,
        updatedAt = now,
    )

    // Every field counts: the old code treated two shifts as equal when any one field matched, so changes went unnoticed.
    private fun changed(
        model: ShiftModel,
        shift: FetchedShift,
    ) = model.storeId != shift.storeId ||
        model.departments != shift.departments ||
        model.activities.map(::asFetched).toSet() != shift.activities.toSet()

    private fun asFetched(activity: ActivityModel) =
        FetchedActivity(activity.description, activity.startDate, activity.endDate, activity.department, activity.timeCode, activity.paid)
}
