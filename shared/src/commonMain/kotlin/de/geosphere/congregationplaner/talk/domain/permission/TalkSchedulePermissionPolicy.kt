package de.geosphere.congregationplaner.talk.domain.permission

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import dev.zacsweers.metro.Inject

/**
 * Permissions for the talk planning of a congregation: talk planners plan, talk planning helpers see the planning and
 * mark speakers as informed (ADR-0023).
 * Note: the binding enforcement must additionally happen in the Firestore security rules.
 */
@Inject
class TalkSchedulePermissionPolicy {
    // Congregation admins need the role TALK_PLANNER too; the admin role alone does not entitle to planning.
    fun canPlanTalks(user: AppUser): Boolean = user.hasRole(CongregationRole.TALK_PLANNER)

    /** See slots, speaker list and talk history: planners and helpers. */
    fun canViewTalkPlanning(user: AppUser): Boolean = canPlanTalks(user) || user.hasRole(CongregationRole.TALK_HELPER)

    /** Mark a speaker as informed (only the field `confirmed` of a slot): planners and helpers. */
    fun canConfirmSpeaker(user: AppUser): Boolean = canViewTalkPlanning(user)
}
