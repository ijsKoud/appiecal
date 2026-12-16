package nl.klrnbk.daan.appiecal.apps.idp.datasource

import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface EntraLinkRepository : JpaRepository<EntraLink, String> {
    /** Row lock until the transaction ends: whoever refreshes a link holds it, so Entra never sees two refreshes of one token. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select l from EntraLink l where l.userId = :userId")
    fun findForUpdate(@Param("userId") userId: String): EntraLink?

    fun findByStateNotAndExpiresAtBefore(state: LinkState, before: Instant): List<EntraLink>
}
