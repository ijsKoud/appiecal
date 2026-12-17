package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Convert
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.Table
import nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule.ShiftDepartment
import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.DepartmentsConverter
import java.time.Instant
import java.util.UUID

/** One shift of a user, kept from the last sync. It is told apart by its start and end; [id] stays the same while those do. */
@Entity
@Table(name = "shift")
class ShiftModel(
    @Id val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id") val userId: String,
    @Column(name = "store_id") var storeId: String,
    @Column(name = "start_date") val startDate: Instant,
    @Column(name = "end_date") val endDate: Instant,
    @Convert(converter = DepartmentsConverter::class) @Column(name = "departments") var departments: List<ShiftDepartment>,
    @Column(name = "created_at") val createdAt: Instant,
    @Column(name = "updated_at") var updatedAt: Instant,
    @OneToMany(mappedBy = "shift", cascade = [CascadeType.ALL], orphanRemoval = true)
    val activities: MutableList<ActivityModel> = mutableListOf(),
)
