package de.geosphere.congregationplaner.user.presentation.management

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_view_families
import congregationplaner.shared.generated.resources.member_view_groups
import congregationplaner.shared.generated.resources.member_view_persons
import org.jetbrains.compose.resources.StringResource

/** How the user management lists the members. */
enum class MemberListView(val label: StringResource) {
    PERSONS(Res.string.member_view_persons),
    FAMILIES(Res.string.member_view_families),
    SERVICE_GROUPS(Res.string.member_view_groups),
}
