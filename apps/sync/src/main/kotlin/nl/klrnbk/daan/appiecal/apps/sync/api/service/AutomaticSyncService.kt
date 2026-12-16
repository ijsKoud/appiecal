package nl.klrnbk.daan.appiecal.apps.sync.api.service

import nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.models.AutomaticSyncModel
import nl.klrnbk.daan.appiecal.apps.sync.providers.datasource.repositories.AutomaticSyncRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AutomaticSyncService(
    private val repository: AutomaticSyncRepository,
) {
    @Transactional
    fun set(
        userId: String,
        enabled: Boolean,
    ) {
        val row = repository.findById(userId).orElse(null)
        if (row == null) repository.save(AutomaticSyncModel(userId, enabled)) else row.enabled = enabled
    }

    fun isEnabled(userId: String) = repository.findById(userId).map { it.enabled }.orElse(false)

    fun enabledUserIds(): List<String> = repository.findAllByEnabledTrue().map { it.userId }.sorted()
}
