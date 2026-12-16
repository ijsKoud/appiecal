package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource

import jakarta.persistence.AttributeConverter
import jakarta.persistence.Converter
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment

/** A shift's departments as one comma separated column. */
@Converter
class DepartmentsConverter : AttributeConverter<List<ShiftDepartment>, String> {
    override fun convertToDatabaseColumn(attribute: List<ShiftDepartment>) = attribute.joinToString(",") { it.name }

    override fun convertToEntityAttribute(dbData: String) =
        dbData.split(",").filter { it.isNotBlank() }.map(ShiftDepartment::valueOf)
}
