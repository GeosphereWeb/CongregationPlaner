package de.geosphere.congregationplaner.congregation.presentation

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.permission.CongregationPermissionPolicy
import de.geosphere.congregationplaner.user.domain.model.AppUser

/** The UI permissions of [user] for the list and the selected [editor]; without a user everything is forbidden. */
internal fun congregationPermissions(
    policy: CongregationPermissionPolicy,
    user: AppUser?,
    editor: CongregationMetadata?,
): CongregationPermissions {
    if (user == null) return CongregationPermissions()
    // A new congregation is created by the global admin including the times; afterwards only the congregation admin
    // changes the times.
    val canEditSelection = editor?.let { if (it.isNew) policy.canCreate(user) else policy.canEdit(user, it) }
    val canEditTimes = editor?.let { if (it.isNew) policy.canCreate(user) else policy.canEditMeetingTimes(user, it) }
    return CongregationPermissions(
        canCreate = policy.canCreate(user),
        canManage = policy.canManageGeneral(user),
        canEditSelection = canEditSelection ?: false,
        canEditMeetingTimes = canEditTimes ?: false,
    )
}

/** With [ownOnly] only the user's own congregation (area "congregation"), otherwise all of the circuit. */
internal fun visibleCongregations(
    all: List<CongregationMetadata>,
    ownOnly: Boolean,
    user: AppUser?,
): List<CongregationMetadata> {
    if (!ownOnly) return all
    val ownId = user?.congregation?.congregationId
    return all.filter { it.id == ownId }
}
