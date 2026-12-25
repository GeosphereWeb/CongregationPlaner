package de.geosphere.congregationplaner.user.domain.model

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef

/**
 * A member of a congregation from `…/congregation/{id}/members/{uid}`.
 *
 * @param uid The ID from Firebase Authentication; serves as document ID. For persons without an account it is an ID
 *   assigned by Firestore.
 * @param approved States whether the congregation admin has approved the user.
 * @param roles The roles of the user in the congregation (ADR-0012); without a role they are a plain member.
 * @param congregation The congregation the member belongs to.
 * @param isGlobalAdmin Global administrators (document in `admins/{uid}`) manage circuits and congregations and have
 *   access in every congregation.
 * @param hasAccount `false` for persons (e.g. children) the admin recorded without their own login; they are never
 *   approved and have no role.
 * @param profile Personal data the admin maintains.
 * @param isMember `false` for a global admin for whom there is no member document: their data is assembled from the
 *   login, and there is nothing they could save as a member.
 */
data class AppUser(
    val uid: String = "",
    val email: String? = null,
    val displayName: String? = null,
    val approved: Boolean = false,
    val roles: Set<CongregationRole> = emptySet(),
    val congregation: CongregationRef? = null,
    val isGlobalAdmin: Boolean = false,
    val hasAccount: Boolean = true,
    val profile: MemberProfile = MemberProfile(),
    val isMember: Boolean = true,
    /** Demo mode: the member may use everything their roles allow, but nothing is written to the database. */
    val isDemo: Boolean = false,
) {
    val label: String
        get() = profile.fullName.takeIf(String::isNotBlank)
            ?: displayName?.takeIf(String::isNotBlank)
            ?: email?.takeIf(String::isNotBlank)
            ?: uid

    /** `true` if the user is approved and has [role]; without approval no role entitles. */
    fun hasRole(role: CongregationRole): Boolean = approved && role in roles
}
