package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource

import nl.klrnbk.daan.appiecal.apps.schedule.PostgresIntegrationTest
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ActivityModel
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ShiftModel
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.repositories.ShiftRepository
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.dao.DataIntegrityViolationException
import java.time.Instant
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ShiftRepositoryTest : PostgresIntegrationTest() {
    @Autowired lateinit var repository: ShiftRepository

    private val day = Instant.parse("2026-12-14T08:00:00Z")

    @BeforeTest
    fun clean() = repository.deleteAll()

    private fun shift(user: String, startsAfterHours: Long, hours: Long = 4): ShiftModel {
        val start = day.plusSeconds(startsAfterHours * 3600)
        return ShiftModel(
            userId = user,
            storeId = "1148",
            startDate = start,
            endDate = start.plusSeconds(hours * 3600),
            departments = listOf(ShiftDepartment.Operatie, ShiftDepartment.Vers),
            createdAt = day,
            updatedAt = day,
        )
    }

    @Test
    fun `finds the shifts that overlap the period, with departments and activities`() {
        val inside = shift("u", 0).also {
            it.activities += ActivityModel(shift = it, description = "Vakkenvullen", startDate = it.startDate, endDate = it.endDate, department = ShiftDepartment.Vers, timeCode = "WRK", paid = true, createdAt = day, updatedAt = day)
        }
        repository.saveAll(listOf(inside, shift("u", 48), shift("other", 0)))

        val found = repository.findOverlapping("u", day, day.plusSeconds(24 * 3600))

        assertEquals(1, found.size)
        assertEquals(listOf(ShiftDepartment.Operatie, ShiftDepartment.Vers), found[0].departments)
        assertEquals("Vakkenvullen", found[0].activities.single().description)
    }

    @Test
    fun `a shift that crosses the start of the period counts, one that only touches it does not`() {
        repository.saveAll(listOf(shift("u", -2), shift("u", -4)))

        val found = repository.findOverlapping("u", day, day.plusSeconds(3600))

        assertEquals(1, found.size) // -2h..+2h overlaps, -4h..0h ends exactly at the start
    }

    @Test
    fun `two shifts of one user at the same time cannot both be stored`() {
        repository.save(shift("u", 0))
        assertFailsWith<DataIntegrityViolationException> { repository.saveAndFlush(shift("u", 0)) }
    }
}
