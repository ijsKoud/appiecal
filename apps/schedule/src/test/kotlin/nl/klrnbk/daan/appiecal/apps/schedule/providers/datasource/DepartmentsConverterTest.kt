package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource

import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import kotlin.test.Test
import kotlin.test.assertEquals

class DepartmentsConverterTest {
    private val converter = DepartmentsConverter()

    @Test
    fun `round trips a list, including an empty one`() {
        val departments = listOf(ShiftDepartment.Operatie, ShiftDepartment.VersFoodServices)
        assertEquals(departments, converter.convertToEntityAttribute(converter.convertToDatabaseColumn(departments)))
        assertEquals(emptyList(), converter.convertToEntityAttribute(converter.convertToDatabaseColumn(emptyList())))
    }

    @Test
    fun `AH team names map to departments and unknown ones do not fail`() {
        assertEquals(ShiftDepartment.OperatieGekoeld, ShiftDepartment.fromAh("OPERATIE GEKOELD"))
        assertEquals(ShiftDepartment.ServiceBalie, ShiftDepartment.fromAh(" serviceBalie "))
        assertEquals(ShiftDepartment.Unknown, ShiftDepartment.fromAh("SOMETHING NEW"))
    }
}
