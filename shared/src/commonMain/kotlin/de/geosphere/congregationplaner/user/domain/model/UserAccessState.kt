package de.geosphere.congregationplaner.user.domain.model

/**
 * Application-wide access state of the signed-in user.
 */
sealed interface UserAccessState {
    /** The state is being determined. */
    data object Loading : UserAccessState

    /** No user is signed in. */
    data object Unauthenticated : UserAccessState

    /** The user is signed in but has not selected a congregation yet. */
    data object CongregationRequired : UserAccessState

    /**
     * The user wants to join a congregation but has not confirmed their e-mail address yet. Only then are they created
     * as a
     * member and wait for approval.
     */
    data class EmailVerificationRequired(val email: String?) : UserAccessState

    /** The user is signed in but not yet approved by the congregation admin. */
    data class NeedsApproval(val user: AppUser) : UserAccessState

    /**
     * The user signed in as global admin but is not (yet) in `admins`. They belong to no congregation; only the
     * operator of
     * the app can add them.
     */
    data class NotGlobalAdmin(val email: String?) : UserAccessState

    /** The user is signed in and approved. */
    data class Authorized(val user: AppUser) : UserAccessState

    /** The user state could not be determined (e.g. Firestore not reachable). */
    /** [message] is the technical reason if there is one. */
    data class Error(val message: String? = null, val missingProfile: Boolean = false) : UserAccessState
}
