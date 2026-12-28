package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_badge_demo
import congregationplaner.shared.generated.resources.member_badge_open
import congregationplaner.shared.generated.resources.member_baptized_lower
import congregationplaner.shared.generated.resources.member_brother
import congregationplaner.shared.generated.resources.member_contact_person
import congregationplaner.shared.generated.resources.member_group_choice
import congregationplaner.shared.generated.resources.member_group_choice_none
import congregationplaner.shared.generated.resources.member_group_duty
import congregationplaner.shared.generated.resources.member_login
import congregationplaner.shared.generated.resources.member_member
import congregationplaner.shared.generated.resources.member_no_account
import congregationplaner.shared.generated.resources.member_sister
import congregationplaner.shared.generated.resources.member_waiting
import congregationplaner.shared.generated.resources.member_you
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupMembers
import de.geosphere.congregationplaner.user.domain.model.listName
import de.geosphere.congregationplaner.user.presentation.labelRes

/** Is a user with account still waiting for approval? Persons without account are never approved. */
internal val AppUser.isPending: Boolean get() = hasAccount && !approved

/** Title of a row of the member list; the own member is marked. */
internal fun memberTitle(member: AppUser, isCurrentUser: Boolean): UiText =
    if (isCurrentUser) UiText(Res.string.member_you, listOf(member.listName)) else rawText(member.listName)

/**
 * The parts of the second line: brother or sister (unbaptized: male or female), the service group [group] with the
 * duty, plus the access (without account, waiting for approval or the roles). Without any information "member".
 */
internal fun memberSubtitle(member: AppUser, group: ServiceGroup? = null): List<UiText> {
    val access = when {
        !member.hasAccount -> listOf(UiText(Res.string.member_no_account))
        member.isPending -> listOf(UiText(Res.string.member_waiting))
        else -> member.roles.sortedBy { it.ordinal }.map { UiText(it.labelRes) }
    }
    val parts = listOfNotNull(member.profile.groupLabel(), group?.labelFor(member)) + access
    return parts.ifEmpty { listOf(UiText(Res.string.member_member)) }
}

private fun ServiceGroup.labelFor(member: AppUser): UiText = member.profile.serviceGroupRole
    ?.let { UiText(Res.string.member_group_duty, listOf(name, UiText(it.labelRes))) }
    ?: rawText(name)

/** "Gruppe Nord · 5": the name and the number of members. */
internal fun serviceGroupTitle(group: ServiceGroupMembers): String = "${group.group.name} · ${group.members.size}"

/** The choice in the member editor; a group that no longer exists counts as none. */
internal fun serviceGroupChoice(profile: MemberProfile, groups: List<ServiceGroup>): UiText {
    val name = groups.firstOrNull { it.id == profile.serviceGroupId }?.name
    return UiText(Res.string.member_group_choice, listOf(name ?: UiText(Res.string.member_group_choice_none)))
}

private fun MemberProfile.groupLabel(): UiText? = when {
    isBrother -> UiText(Res.string.member_brother)
    isSister -> UiText(Res.string.member_sister)
    gender != null -> UiText(gender.labelRes)
    baptized -> UiText(Res.string.member_baptized_lower)
    else -> null
}

/** The place of [member] in the family: the contact person or the relation to them; `null` without a family. */
internal fun familyRole(member: AppUser, isHead: Boolean): UiText? = if (isHead) {
    UiText(Res.string.member_contact_person)
} else {
    member.profile.relationToHead?.let { UiText(it.labelRes) }
}

/** The login address; `null` for persons without account or without a known address. */
internal fun memberLoginEmail(member: AppUser): UiText? = member.email?.takeIf { member.hasAccount && it.isNotBlank() }
    ?.let { UiText(Res.string.member_login, listOf(it)) }

/** Badge at the end of the row: open while approval is pending, otherwise demo in demo mode. */
internal fun memberBadge(member: AppUser): UiText? = when {
    member.isPending -> UiText(Res.string.member_badge_open)
    member.isDemo -> UiText(Res.string.member_badge_demo)
    else -> null
}
