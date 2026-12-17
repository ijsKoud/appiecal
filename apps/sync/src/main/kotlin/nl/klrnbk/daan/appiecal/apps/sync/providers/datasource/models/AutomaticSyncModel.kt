package nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.models

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table

/** Whether the scheduled sync keeps a user's calendar up to date. A user without a row has it off. */
@Entity
@Table(name = "automatic_sync")
class AutomaticSyncModel(
    @Id @Column(name = "user_id") val userId: String,
    @Column(name = "enabled") var enabled: Boolean,
)
