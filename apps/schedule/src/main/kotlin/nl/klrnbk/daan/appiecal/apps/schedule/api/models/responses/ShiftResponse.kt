package nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ShiftModel
import java.time.Instant

/** One shift of a user. The id stays the same while the shift's start and end do, so it can name a calendar event. */
data class ShiftResponse(
    @field:Schema(example = "fcb42be0-7988-4ae8-83af-1d453b0a423e") val id: String,
    @field:Schema(example = "1148") val storeId: String,
    @field:Schema(example = "2026-12-14T07:00:00Z") val startDate: Instant,
    @field:Schema(example = "2026-12-14T11:00:00Z") val endDate: Instant,
    @field:Schema(example = "2026-12-10T20:00:00Z") val createdAt: Instant,
    @field:Schema(example = "2026-12-12T20:00:00Z") val updatedAt: Instant,
    @field:Schema(example = "[\"Operatie\"]") val departments: List<ShiftDepartment>,
    val activities: List<ActivityResponse>,
) {
    companion object {
        fun from(model: ShiftModel) =
            ShiftResponse(
                model.id,
                model.storeId,
                model.startDate,
                model.endDate,
                model.createdAt,
                model.updatedAt,
                model.departments,
                model.activities.map(ActivityResponse::from).sortedBy { it.startDate },
            )
    }
}
