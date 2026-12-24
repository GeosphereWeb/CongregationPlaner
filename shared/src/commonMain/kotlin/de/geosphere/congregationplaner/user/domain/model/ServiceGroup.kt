package de.geosphere.congregationplaner.user.domain.model

/** A field service group of the congregation (`…/congregation/{id}/serviceGroups/{groupId}`, ADR-0055). */
data class ServiceGroup(val id: String = "", val name: String = "") {
    companion object {
        const val MAX_NAME_LENGTH = 40
    }
}

/** Values of the Firestore field `serviceGroupRole`: the task of a member in the own service group. */
enum class ServiceGroupRole(val label: String) {
    LEADER("Gruppenleiter"),
    ASSISTANT("Helfer"),
    ;

    companion object {
        fun fromValue(value: String?): ServiceGroupRole? = entries.firstOrNull { it.name == value }
    }
}

data class ServiceGroupMembers(val group: ServiceGroup, val members: List<AppUser>)

/** The members grouped by service group; [unassigned] belong to none, or to one that no longer exists. */
data class ServiceGroupOverview(val groups: List<ServiceGroupMembers>, val unassigned: List<AppUser>)

/** Leader first, then the assistants; within these the order of [members] stays. Empty groups are listed too. */
fun serviceGroupOverview(groups: List<ServiceGroup>, members: List<AppUser>): ServiceGroupOverview {
    val byGroup = members.groupBy { it.profile.serviceGroupId }
    val ids = groups.map { it.id }.toSet()
    return ServiceGroupOverview(
        groups = groups.map { group ->
            ServiceGroupMembers(
                group,
                byGroup[group.id].orEmpty().sortedWith(compareBy(nullsLast()) { it.profile.serviceGroupRole }),
            )
        },
        unassigned = members.filterNot { it.profile.serviceGroupId in ids },
    )
}

/** Domain errors around service groups; the messages are shown in the UI as they are. */
sealed class ServiceGroupException(message: String) : Exception(message) {
    class NotAllowed : ServiceGroupException("Dafür fehlt dir die Berechtigung.")

    class InvalidName :
        ServiceGroupException("Der Name muss 1 bis ${ServiceGroup.MAX_NAME_LENGTH} Zeichen lang sein.")

    class DuplicateName : ServiceGroupException("Eine Dienstgruppe mit diesem Namen gibt es schon.")

    class LeaderExists(leader: String) : ServiceGroupException("Die Gruppe hat schon einen Gruppenleiter: $leader.")

    class RoleNotAllowed :
        ServiceGroupException(
            "Gruppenleiter kann nur ein Ältester oder Dienstamtgehilfe sein, Helfer nur ein getaufter Bruder.",
        )
}
