package de.geosphere.congregationplaner.user.domain.model

/** A family of the congregation (ADR-0032): [head] is the contact person, [relatives] name them as their head. */
data class Family(val head: AppUser, val relatives: List<AppUser>) {
    val title: String get() = "Familie ${head.profile.lastName.ifBlank { head.label }}"
}

/** The members grouped by family; [singles] belong to none. */
data class FamilyOverview(val families: List<Family>, val singles: List<AppUser>)

private val relativeOrder = compareBy<AppUser> { it.profile.relationToHead }.then(memberNameOrder)

/**
 * Groups [members] by family. Families are sorted by the name of the head, relatives by relation and name; the singles
 * keep their order. Every member is listed exactly once: whoever names an unknown head, or one who has a head of their
 * own, counts as single.
 */
fun familyOverview(members: List<AppUser>): FamilyOverview {
    val uids = members.map { it.uid }.toSet()
    val relativesByHead = members.groupBy { it.profile.familyHeadId }
    val families = members
        .filter { it.profile.familyHeadId !in uids }
        .sortedWith(memberNameOrder)
        .mapNotNull { head ->
            relativesByHead[head.uid]?.let { relatives ->
                Family(head, relatives.sortedWith(relativeOrder))
            }
        }
    val listed = families.flatMap { it.relatives + it.head }.map { it.uid }.toSet()
    return FamilyOverview(families, members.filterNot { it.uid in listed })
}
