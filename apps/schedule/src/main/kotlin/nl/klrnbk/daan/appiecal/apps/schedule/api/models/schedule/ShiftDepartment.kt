package nl.klrnbk.daan.appiecal.apps.schedule.api.models.schedule

/** The department of a shift or activity, as AH names it. */
enum class ShiftDepartment(
    val label: String,
) {
    Management("Management"),
    Operatie("Operatie"),
    OperatieGekoeld("Operatie gekoeld"),
    OperatieKwaliteit("Operatie kwaliteit"),
    Service("Service"),
    ServiceIndirect("Service indirect"),
    ServiceZelfScan("Service zelfscan"),
    ServiceBalie("Servicebalie"),
    Vers("Vers"),
    VersFoodServices("Vers foodservices"),
    Unknown("Onbekend"),
    ;

    companion object {
        /** AH's team name; a name we do not know becomes [Unknown] instead of failing the sync. */
        fun fromAh(team: String): ShiftDepartment =
            when (team.trim().uppercase()) {
                "MANAGEMENT" -> Management
                "OPERATIE" -> Operatie
                "OPERATIE GEKOELD" -> OperatieGekoeld
                "OPERATIE KWALITEIT" -> OperatieKwaliteit
                "SERVICE" -> Service
                "SERVICE INDIRECT" -> ServiceIndirect
                "SERVICE ZELFSCAN" -> ServiceZelfScan
                "SERVICEBALIE" -> ServiceBalie
                "VERS" -> Vers
                "VERS FOODSERVICES" -> VersFoodServices
                else -> Unknown
            }
    }
}
