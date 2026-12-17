package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import java.time.Instant
import java.util.UUID

/** A part of a shift, such as a break or a stretch in one department. Replaced as a whole when the shift's activities change. */
@Entity
@Table(name = "shift_activity")
class ActivityModel(
    @Id val id: String = UUID.randomUUID().toString(),
    @ManyToOne @JoinColumn(name = "shift_id", nullable = false) val shift: ShiftModel,
    @Column(name = "description") val description: String,
    @Column(name = "start_date") val startDate: Instant,
    @Column(name = "end_date") val endDate: Instant,
    @Enumerated(EnumType.STRING) @Column(name = "department") val department: ShiftDepartment,
    @Column(name = "time_code") val timeCode: String,
    @Column(name = "paid") val paid: Boolean,
    @Column(name = "created_at") val createdAt: Instant,
    @Column(name = "updated_at") val updatedAt: Instant,
)
