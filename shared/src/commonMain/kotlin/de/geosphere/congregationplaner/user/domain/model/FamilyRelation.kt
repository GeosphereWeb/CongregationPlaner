package de.geosphere.congregationplaner.user.domain.model

/** Values of the Firestore field `relationToHead`: the relation to the family head (ADR-0032). */
enum class FamilyRelation(val label: String) {
    SPOUSE("Ehepartner"),
    CHILD("Kind"),
    OTHER("Sonstige"),
    ;

    companion object {
        fun fromValue(value: String?): FamilyRelation? = entries.firstOrNull { it.name == value }
    }
}

/**
 * The members [uid] can choose as family head, sorted by name: all others without a head of their own. Whoever is a
 * head themselves cannot be assigned to anyone (no chains); [uid] is `null` for a new person.
 */
fun familyHeadCandidates(members: List<AppUser>, uid: String?): List<AppUser> =
    if (uid != null && familyOf(members, uid).isNotEmpty()) {
        emptyList()
    } else {
        members.filter { it.uid != uid && it.profile.familyHeadId == null }.sortedBy { it.label.lowercase() }
    }

/** The members that have [headUid] as family head, sorted by name. */
fun familyOf(members: List<AppUser>, headUid: String): List<AppUser> =
    members.filter { it.profile.familyHeadId == headUid }.sortedBy { it.label.lowercase() }
