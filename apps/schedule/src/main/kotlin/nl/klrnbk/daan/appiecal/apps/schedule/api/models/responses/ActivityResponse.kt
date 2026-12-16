package nl.klrnbk.daan.appiecal.apps.schedule.api.models.responses

import io.swagger.v3.oas.annotations.media.Schema
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ActivityModel
import java.time.Instant

/** A part of a shift, such as a break or a stretch in one department. */
data class ActivityResponse(
    @field:Schema(example = "44a275cb-fb32-41c1-ad22-2c522028e6bc") val id: String,
    @field:Schema(example = "Promotie") val description: String,
    @field:Schema(example = "2026-12-14T07:00:00Z") val startDate: Instant,
    @field:Schema(example = "2026-12-14T11:00:00Z") val endDate: Instant,
    @field:Schema(example = "Vers") val department: ShiftDepartment,
    @field:Schema(example = "WRK") val timeCode: String,
    @field:Schema(example = "true") val paid: Boolean,
) {
    companion object {
        fun from(model: ActivityModel) =
            ActivityResponse(model.id, model.description, model.startDate, model.endDate, model.department, model.timeCode, model.paid)
    }
}
