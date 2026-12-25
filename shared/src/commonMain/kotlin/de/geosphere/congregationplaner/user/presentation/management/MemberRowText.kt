package de.geosphere.congregationplaner.user.presentation.management

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupMembers
import de.geosphere.congregationplaner.user.domain.model.listName

/** Is a user with account still waiting for approval? Persons without account are never approved. */
internal val AppUser.isPending: Boolean get() = hasAccount && !approved

/** Title of a row of the member list; the own member is marked with "(du)". */
internal fun memberTitle(member: AppUser, isCurrentUser: Boolean): String =
    if (isCurrentUser) "${member.listName} (du)" else member.listName

/**
 * Second line: brother or sister (unbaptized: male or female), the service group [group] with the duty ("Gruppe Nord
 * (Helfer)"), plus the access ("Ohne Konto", "Wartet auf Freigabe" or the roles), e.g. "Bruder · Vortragsplaner".
 * Without any information "Mitglied".
 */
internal fun memberSubtitle(member: AppUser, group: ServiceGroup? = null): String {
    val access = when {
        !member.hasAccount -> "Ohne Konto"
        member.isPending -> "Wartet auf Freigabe"
        else -> member.roles.sortedBy { it.ordinal }.joinToString(" · ") { it.label }.ifEmpty { null }
    }
    val parts = listOfNotNull(member.profile.groupLabel(), group?.labelFor(member), access)
    return parts.joinToString(" · ").ifEmpty { "Mitglied" }
}

private fun ServiceGroup.labelFor(member: AppUser): String =
    name + member.profile.serviceGroupRole?.let { " (${it.label})" }.orEmpty()

/** "Gruppe Nord · 5": the name and the number of members. */
internal fun serviceGroupTitle(group: ServiceGroupMembers): String = "${group.group.name} · ${group.members.size}"

/** The choice in the member editor; a group that no longer exists counts as none. */
internal fun serviceGroupChoice(profile: MemberProfile, groups: List<ServiceGroup>): String =
    "Dienstgruppe: ${groups.firstOrNull { it.id == profile.serviceGroupId }?.name ?: "keine"}"

private fun MemberProfile.groupLabel(): String? = when {
    isBrother -> "Bruder"
    isSister -> "Schwester"
    gender != null -> gender.label
    else -> "getauft".takeIf { baptized }
}

/** The place of [member] in the family: the contact person or the relation to them; `null` without a family. */
internal fun familyRole(member: AppUser, isHead: Boolean): String? =
    if (isHead) "Ansprechpartner" else member.profile.relationToHead?.label

/** "Anmeldung: name@beispiel.de"; `null` for persons without account or without a known address. */
internal fun memberLoginEmail(member: AppUser): String? =
    member.email?.takeIf { member.hasAccount && it.isNotBlank() }?.let { "Anmeldung: $it" }

/** Badge at the end of the row: "offen" while approval is pending, otherwise "Demo" in demo mode. */
internal fun memberBadge(member: AppUser): String? = when {
    member.isPending -> "offen"
    member.isDemo -> "Demo"
    else -> null
}
