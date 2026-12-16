package nl.klrnbk.daan.appiecal.apps.idp.datasource

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.time.Instant

/** A user's AH (Azure Entra) login. Both tokens are encrypted; use [nl.klrnbk.daan.appiecal.apps.idp.helpers.EncryptionHelper]. */
@Entity
@Table(name = "entra_link")
class EntraLink(
    @Id @Column(name = "user_id") val userId: String,
    @Column(name = "access_token") var accessToken: String,
    @Column(name = "refresh_token") var refreshToken: String,
    @Column(name = "expires_at") var expiresAt: Instant,
    @Enumerated(EnumType.STRING) @Column(name = "state") var state: LinkState = LinkState.LINKED,
    @Column(name = "last_error") var lastError: String? = null,
    @Column(name = "last_refreshed_at") var lastRefreshedAt: Instant? = null,
)
