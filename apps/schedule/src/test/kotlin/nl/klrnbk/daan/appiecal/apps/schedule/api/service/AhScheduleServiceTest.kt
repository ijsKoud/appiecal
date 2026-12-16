package nl.klrnbk.daan.appiecal.apps.schedule.api.service

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.AhGraphqlClient
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhActivity
import nl.klrnbk.daan.appiecal.apps.schedule.providers.clients.models.AhShift
import org.mockito.Mockito.mock
import java.time.Instant
import kotlin.test.Test
import kotlin.test.assertEquals

class AhScheduleServiceTest {
    private val shifts = listOf(
        AhShift("2026-12-14T08:00:00", "2026-12-14T16:00:00", storeId = "1148", teamNames = listOf("OPERATIE", "VERS")),
        AhShift("2026-12-15T08:00:00", "2026-12-15T12:00:00", storeId = "2000", teamNames = listOf("SERVICE")),
    )
    private val activities = mapOf(
        "1148" to listOf(
            AhActivity("2026-12-14T08:00:00", "2026-12-14T12:00:00", "Vakkenvullen", "VERS", "WRK"),
            AhActivity("2026-12-14T12:00:00", "2026-12-14T12:30:00", "Pauze", "VERS", "BRK", unpaid = true),
            AhActivity("2026-12-14T15:00:00", "2026-12-14T17:00:00", "Loopt over", "VERS", "WRK"),
        ),
        // Same hours as the first shift, but another store: must not end up there.
        "2000" to listOf(AhActivity("2026-12-14T09:00:00", "2026-12-14T10:00:00", "Andere winkel", "SERVICE", "WRK")),
    )

    // Mockito's argument matchers do not mix with Kotlin's null checks, so the stub answers by method and store.
    private val client =
        mock(AhGraphqlClient::class.java) { call ->
            when (call.method.name) {
                "shifts" -> shifts
                "activities" -> activities.getValue(call.arguments[1] as String)
                else -> null
            }
        }
    private val service = AhScheduleService(client)
    private val from = Instant.parse("2026-12-13T00:00:00Z")
    private val to = Instant.parse("2026-12-20T00:00:00Z")

    @Test
    fun `puts each activity in the shift of its store that contains it`() {
        val result = service.shifts("tok", from, to)

        assertEquals(2, result.size)
        val first = result[0]
        assertEquals(listOf("Vakkenvullen", "Pauze"), first.activities.map { it.description })
        assertEquals(listOf(true, false), first.activities.map { it.paid })
        assertEquals(emptyList(), result[1].activities)
    }

    @Test
    fun `reads times as AH local time and maps the departments`() {
        val first = service.shifts("tok", from, to)[0]

        assertEquals(Instant.parse("2026-12-14T07:00:00Z"), first.startDate)
        assertEquals(listOf(ShiftDepartment.Operatie, ShiftDepartment.Vers), first.departments)
        assertEquals(ShiftDepartment.Vers, first.activities[0].department)
    }
}
