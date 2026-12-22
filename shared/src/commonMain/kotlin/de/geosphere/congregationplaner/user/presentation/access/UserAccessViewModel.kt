package de.geosphere.congregationplaner.user.presentation.access

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.firestore.DemoModeGate
import de.geosphere.congregationplaner.notification.domain.usecase.CleanUpOldNotificationsUseCase
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.UserAccessState
import de.geosphere.congregationplaner.user.domain.usecase.GetAdminContactsUseCase
import de.geosphere.congregationplaner.user.domain.usecase.ObserveUserAccessUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlin.time.Clock

@OptIn(ExperimentalCoroutinesApi::class)
@Inject
class UserAccessViewModel(
    private val observeUserAccess: ObserveUserAccessUseCase,
    private val getAdminContacts: GetAdminContactsUseCase,
    private val cleanUpOldNotifications: CleanUpOldNotificationsUseCase,
) : ViewModel() {
    private val session = MutableStateFlow<AuthSession>(AuthSession.Unknown)
    private val contactsRetry = MutableStateFlow(0)

    val accessState: StateFlow<UserAccessState> = session
        .flatMapLatest { session ->
            when (session) {
                AuthSession.Unknown -> flowOf(UserAccessState.Loading)
                AuthSession.SignedOut -> flowOf(UserAccessState.Unauthenticated)
                is AuthSession.SignedIn -> observeUserAccess(session.user, session.congregation, session.globalLogin)
            }
        }
        // Demo mode follows the signed-in member: any other state (signed out, pending, normal member) switches it off.
        .onEach { state -> DemoModeGate.set((state as? UserAccessState.Authorized)?.user?.isDemo == true) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, UserAccessState.Loading)

    init {
        // Once per signed-in member and congregation, on Android and desktop alike; the use case acts only for the
        // congregation admin (CP-272). A failure is ignored on purpose: the next start tries again.
        accessState
            .mapNotNull { (it as? UserAccessState.Authorized)?.user }
            .distinctUntilChangedBy { it.uid to it.congregation }
            .onEach { cleanUpOldNotifications(it, Clock.System.now()) }
            .launchIn(viewModelScope)
    }

    /** Die Admins der Versammlung, solange der Nutzer auf seine Freigabe wartet. */
    val adminContacts: StateFlow<AdminContactsState> = combine(accessState, session, contactsRetry) {
            state,
            session,
            _,
        ->
        (session as? AuthSession.SignedIn)?.congregation.takeIf { state is UserAccessState.NeedsApproval }
    }
        .flatMapLatest { congregation ->
            if (congregation == null) {
                flowOf(AdminContactsState.Loading)
            } else {
                flow<AdminContactsState> {
                    emit(AdminContactsState.Loading)
                    emit(
                        getAdminContacts(congregation).fold(
                            onSuccess = { AdminContactsState.Loaded(it) },
                            onFailure = { AdminContactsState.Failed },
                        ),
                    )
                }
            }
        }.stateIn(viewModelScope, SharingStarted.Eagerly, AdminContactsState.Loading)

    /**
     * [congregation] ist die im Login gewählte Versammlung; `null`, solange noch keine gewählt wurde. [globalLogin]
     * ist gesetzt, wenn sich der Nutzer als globaler Admin angemeldet hat.
     */
    fun onSignedIn(user: FirebaseUser, congregation: CongregationRef?, globalLogin: Boolean = false) {
        session.value = AuthSession.SignedIn(user, congregation, globalLogin, retry = 0)
    }

    fun onSignedOut() {
        session.value = AuthSession.SignedOut
    }

    /** Liest den Nutzerstatus erneut vom Server, z. B. nachdem ein Admin die Freigabe erteilt hat. */
    fun refresh() {
        contactsRetry.update { it + 1 }
        session.update { current ->
            if (current is AuthSession.SignedIn) current.copy(retry = current.retry + 1) else current
        }
    }

    private sealed interface AuthSession {
        data object Unknown : AuthSession

        data object SignedOut : AuthSession

        data class SignedIn(
            val user: FirebaseUser,
            val congregation: CongregationRef?,
            val globalLogin: Boolean,
            val retry: Int,
        ) : AuthSession
    }
}
