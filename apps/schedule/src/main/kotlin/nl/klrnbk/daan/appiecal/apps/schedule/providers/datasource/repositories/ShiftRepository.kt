package nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.repositories

import nl.klrnbk.daan.appiecal.apps.schedule.providers.datasource.models.ShiftModel
import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import java.time.Instant

interface ShiftRepository : JpaRepository<ShiftModel, String> {
    /** The user's shifts that overlap the period, with their activities, earliest first. A shift that only touches its edge does not count. */
    @EntityGraph(attributePaths = ["activities"])
    @Query("select s from ShiftModel s where s.userId = :userId and s.startDate < :to and s.endDate > :from order by s.startDate")
    fun findOverlapping(
        @Param("userId") userId: String,
        @Param("from") from: Instant,
        @Param("to") to: Instant,
    ): List<ShiftModel>
}
