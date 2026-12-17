package nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.repositories

import nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.models.AutomaticSyncModel
import org.springframework.data.jpa.repository.JpaRepository

interface AutomaticSyncRepository : JpaRepository<AutomaticSyncModel, String> {
    fun findAllByEnabledTrue(): List<AutomaticSyncModel>
}
