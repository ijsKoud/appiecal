package nl.klrnbk.daan.appiecal.apps.schedule.api.service

import nl.klrnbk.daan.appiecal.apps.schedule.PostgresIntegrationTest
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedActivity
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.FetchedShift
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.repositories.ShiftRepository
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class ShiftServiceTest : PostgresIntegrationTest() {
    @Autowired lateinit var service: ShiftService
    @Autowired lateinit var repository: ShiftRepository

    private val day = Instant.parse("2026-12-14T07:00:00Z")
    private val from = day.minusSeconds(3600)
    private val to = day.plusSeconds(7 * 24 * 3600)

    @BeforeTest
    fun clean() = repository.deleteAll()

    private fun shift(
        startHours: Long = 0,
        store: String = "1148",
        activity: String = "Vers",
    ): FetchedShift {
        val start = day.plusSeconds(startHours * 3600)
        val end = start.plusSeconds(4 * 3600)
        return FetchedShift(store, start, end, listOf(ShiftDepartment.Vers), listOf(FetchedActivity(activity, start, end, ShiftDepartment.Vers, "WRK", true)))
    }

    @Test
    fun `stores new shifts with their activities`() {
        val result = service.reconcile("u", from, to, listOf(shift(0), shift(24)))

        assertEquals(2, result.created)
        assertEquals(0, result.updated)
        assertEquals(2, service.find("u", from, to).size)
        assertEquals("Vers", service.find("u", from, to)[0].activities.single().description)
    }

    @Test
    fun `an unchanged fetch changes nothing`() {
        val first = service.reconcile("u", from, to, listOf(shift(0))).shifts.single()

        val again = service.reconcile("u", from, to, listOf(shift(0)))

        assertEquals(0, again.created + again.updated + again.deleted.size)
        assertEquals(first.id, again.shifts.single().id)
        // Postgres keeps microseconds (and rounds), Linux clocks have nanoseconds: equal to the microsecond is equal.
        assertTrue(java.time.Duration.between(first.updatedAt, again.shifts.single().updatedAt).abs() <= java.time.Duration.ofNanos(1000))
    }

    @Test
    fun `a changed store or activity updates the shift in place and keeps its id`() {
        val id = service.reconcile("u", from, to, listOf(shift(0), shift(24))).shifts[0].id

        val result = service.reconcile("u", from, to, listOf(shift(0, store = "2000"), shift(24, activity = "Kassa")))

        assertEquals(2, result.updated)
        assertEquals(id, result.shifts[0].id)
        assertEquals("2000", service.find("u", from, to)[0].storeId)
        assertEquals("Kassa", service.find("u", from, to)[1].activities.single().description)
        assertEquals(2, repository.count())
    }

    @Test
    fun `a shift that moved is a removed one and a new one`() {
        val oldId = service.reconcile("u", from, to, listOf(shift(0))).shifts.single().id

        val result = service.reconcile("u", from, to, listOf(shift(2)))

        assertEquals(1, result.created)
        assertEquals(listOf(oldId), result.deleted)
        assertNotEquals(oldId, result.shifts.single().id)
    }

    @Test
    fun `shifts gone from AH are deleted, but only inside the period and only for this user`() {
        service.reconcile("u", from, to, listOf(shift(0), shift(24)))
        service.reconcile("other", from, to, listOf(shift(0)))
        service.reconcile("u", to.plusSeconds(24 * 3600), to.plusSeconds(10 * 24 * 3600), listOf(shift(24 * 9)))

        val result = service.reconcile("u", from, to, listOf(shift(24)))

        assertEquals(1, result.deleted.size)
        assertEquals(1, service.find("other", from, to).size)
        assertEquals(1, service.find("u", to.plusSeconds(24 * 3600), to.plusSeconds(10 * 24 * 3600)).size)
        assertTrue(service.find("u", from, to).size == 1)
    }

    @Test
    fun `two fetched shifts with the same times are stored once`() {
        val result = service.reconcile("u", from, to, listOf(shift(0), shift(0)))

        assertEquals(1, result.created)
        assertEquals(1, repository.count())
    }
}
