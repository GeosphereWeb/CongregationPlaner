package de.geosphere.congregationplaner.user.presentation.management

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupMembers
import de.geosphere.congregationplaner.user.domain.model.listName

/** Wartet ein Nutzer mit Konto noch auf die Freigabe? Personen ohne Konto werden nie freigegeben. */
internal val AppUser.isPending: Boolean get() = hasAccount && !approved

/** Titel einer Zeile der Mitgliederliste; das eigene Mitglied ist mit „(du)“ markiert. */
internal fun memberTitle(member: AppUser, isCurrentUser: Boolean): String =
    if (isCurrentUser) "${member.listName} (du)" else member.listName

/**
 * Zweite Zeile: Bruder oder Schwester (ungetauft: männlich oder weiblich), die Dienstgruppe [group] mit der Aufgabe
 * („Gruppe Nord (Helfer)“), dazu der Zugang („Ohne Konto“, „Wartet
 * auf Freigabe“ oder die Rollen), z. B. „Bruder · Vortragsplaner“. Ohne jede Angabe „Mitglied“.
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

/** „Gruppe Nord · 5“: the name and the number of members. */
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

/** „Anmeldung: name@beispiel.de“; `null` für Personen ohne Konto oder ohne bekannte Adresse. */
internal fun memberLoginEmail(member: AppUser): String? =
    member.email?.takeIf { member.hasAccount && it.isNotBlank() }?.let { "Anmeldung: $it" }

/** Marke am Ende der Zeile: „offen“ bei wartender Freigabe, sonst „Demo“ im Demomodus. */
internal fun memberBadge(member: AppUser): String? = when {
    member.isPending -> "offen"
    member.isDemo -> "Demo"
    else -> null
}
