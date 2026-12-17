package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.UserAccessState
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map

/**
 * Ermittelt den [UserAccessState] für den angemeldeten Firebase-Nutzer in der gewählten Versammlung und
 * hält ihn aktuell, sodass Freigaben und Rollenänderungen ohne erneute Anmeldung wirksam werden.
 *
 * Globale Admins brauchen weder Versammlung noch Freigabe; die App legt für sie kein Mitgliedsdokument an und sie
 * sehen keine Versammlungsdaten (ADR-0013). Nur wenn sie dort ausdrücklich Mitglied sind, gelten ihre Rollen.
 * Wer sich mit [globalLogin] anmeldet, aber kein globaler Admin ist, wird nicht Mitglied der lokal gemerkten
 * Versammlung, sondern bekommt [UserAccessState.NotGlobalAdmin].
 */
@Inject
class ObserveUserAccessUseCase(private val userRepository: UserRepository) {
    operator fun invoke(
        authUser: FirebaseUser?,
        congregation: CongregationRef?,
        globalLogin: Boolean = false,
    ): Flow<UserAccessState> {
        if (authUser == null) return flowOf(UserAccessState.Unauthenticated)

        return flow {
            emit(UserAccessState.Loading)
            val isGlobalAdmin = userRepository.isGlobalAdmin(authUser.uid).getOrElse { exception ->
                emit(UserAccessState.Error(exception.message ?: DEFAULT_ERROR_MESSAGE))
                return@flow
            }
            when {
                isGlobalAdmin -> emitAll(globalAdminAccess(authUser, congregation))
                globalLogin -> emit(UserAccessState.NotGlobalAdmin(authUser.email))
                congregation == null -> emit(UserAccessState.CongregationRequired)
                else -> memberAccess(authUser, congregation)
            }
        }.catch { exception ->
            if (exception is CancellationException) throw exception
            emit(UserAccessState.Error(exception.message ?: DEFAULT_ERROR_MESSAGE))
        }
    }

    private suspend fun FlowCollector<UserAccessState>.memberAccess(
        authUser: FirebaseUser,
        congregation: CongregationRef,
    ) {
        // Only a confirmed e-mail address may ask to join; existing members keep their access.
        if (!authUser.emailVerified && userRepository.observeUser(congregation, authUser.uid).first() == null) {
            emit(UserAccessState.EmailVerificationRequired(authUser.email))
            return
        }
        val user = userRepository.getOrCreateUser(authUser, congregation).getOrElse { exception ->
            emit(UserAccessState.Error(exception.message ?: DEFAULT_ERROR_MESSAGE))
            return
        }
        emit(user.toAccessState())
        emitAll(
            userRepository.observeUser(congregation, authUser.uid).map { observed ->
                observed?.toAccessState() ?: UserAccessState.Error(MISSING_USER_MESSAGE)
            },
        )
    }

    private fun globalAdminAccess(authUser: FirebaseUser, congregation: CongregationRef?): Flow<UserAccessState> {
        // Ein Ausfall beim Lesen der Kontaktdaten sperrt den globalen Admin nicht aus der App aus.
        val adminProfile = userRepository.observeGlobalAdminProfile(authUser.uid).catch { emit(MemberProfile()) }
        val globalOnly = AppUser(
            uid = authUser.uid,
            email = authUser.email,
            displayName = authUser.displayName,
            approved = true,
            congregation = congregation,
            isGlobalAdmin = true,
            isMember = false,
        )
        if (congregation == null) {
            return adminProfile.map { profile -> UserAccessState.Authorized(globalOnly.copy(profile = profile)) }
        }
        // Ein Mitgliedsdokument wird nur beobachtet, nie angelegt: Rollen gelten nur dort, wo er ausdrücklich
        // Mitglied ist. Ohne eines gelten die Kontaktdaten aus dem Admin-Dokument.
        return combine(userRepository.observeUser(congregation, authUser.uid), adminProfile) { member, profile ->
            UserAccessState.Authorized((member ?: globalOnly.copy(profile = profile)).copy(isGlobalAdmin = true))
        }
    }

    private fun AppUser.toAccessState(): UserAccessState = if (approved) {
        UserAccessState.Authorized(this)
    } else {
        UserAccessState.NeedsApproval(this)
    }

    private companion object {
        const val DEFAULT_ERROR_MESSAGE = "Nutzerstatus konnte nicht ermittelt werden."
        const val MISSING_USER_MESSAGE = "Nutzerprofil wurde nicht gefunden."
    }
}
