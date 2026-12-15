package nl.klrnbk.daan.appiecal.apps.calendar.datasource

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

@Entity
@Table(name = "calendar_credentials")
data class CalendarCredentials(
    @Id val id: String = UUID.randomUUID().toString(),
    @Column(name = "user_id") val userId: String,
    @Column(name = "provider") val provider: String = "caldav",
    @Column(name = "auth_scope") val authScope: String,
    /** Encrypted; use [nl.klrnbk.daan.appiecal.apps.calendar.helpers.EncryptionHelper]. */
    @Column(name = "auth_token") val authToken: String,
    @Column(name = "base_url") val baseUrl: String,
    @Column(name = "principal_url") val principalUrl: String,
    @Column(name = "calendar_home_set_url") val calendarHomeSetUrl: String,
    @Column(name = "calendar_url") val calendarUrl: String? = null,
)

interface CalendarCredentialsRepository : JpaRepository<CalendarCredentials, String> {
    fun findByUserId(userId: String): CalendarCredentials?

    fun deleteByUserId(userId: String)
}
