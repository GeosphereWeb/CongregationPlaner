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
 * Determines the [UserAccessState] for the signed-in Firebase user in the selected congregation and keeps it up to
 * date, so that approvals and role changes take effect without signing in again.
 *
 * Global admins need neither congregation nor approval; the app creates no member document for them and they see no
 * congregation data (ADR-0013). Only if they are explicitly a member there do their roles apply. Whoever signs in with
 * [globalLogin] but is not a global admin does not become a member of the locally remembered congregation but gets
 * [UserAccessState.NotGlobalAdmin].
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
        // A failure reading the contact data does not lock the global admin out of the app.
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
        // A member document is only observed, never created: roles apply only where they are explicitly a member.
        // Without one
        // the contact data from the admin document applies.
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
