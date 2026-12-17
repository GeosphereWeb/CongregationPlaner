package de.geosphere.congregationplaner.user.domain.model

/**
 * Anwendungsweiter Zugriffsstatus des angemeldeten Nutzers.
 */
sealed interface UserAccessState {
    /** Der Status wird gerade ermittelt. */
    data object Loading : UserAccessState

    /** Es ist kein Nutzer angemeldet. */
    data object Unauthenticated : UserAccessState

    /** Der Nutzer ist angemeldet, hat aber noch keine Versammlung gewählt. */
    data object CongregationRequired : UserAccessState

    /**
     * Der Nutzer möchte einer Versammlung beitreten, hat seine E-Mail-Adresse aber noch nicht bestätigt. Erst danach
     * wird er als Mitglied angelegt und wartet auf die Freigabe.
     */
    data class EmailVerificationRequired(val email: String?) : UserAccessState

    /** Der Nutzer ist angemeldet, aber vom Versammlungsadmin noch nicht freigegeben. */
    data class NeedsApproval(val user: AppUser) : UserAccessState

    /**
     * Der Nutzer hat sich als globaler Admin angemeldet, steht aber (noch) nicht in `admins`. Er gehört zu keiner
     * Versammlung; eintragen kann ihn nur der Betreiber der App.
     */
    data class NotGlobalAdmin(val email: String?) : UserAccessState

    /** Der Nutzer ist angemeldet und freigegeben. */
    data class Authorized(val user: AppUser) : UserAccessState

    /** Der Nutzerstatus konnte nicht ermittelt werden (z. B. Firestore nicht erreichbar). */
    data class Error(val message: String) : UserAccessState
}
