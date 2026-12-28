package de.geosphere.congregationplaner

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import de.geosphere.congregationplaner.auth.data.FirebaseSupport
import de.geosphere.congregationplaner.auth.di.AuthGraph
import de.geosphere.congregationplaner.auth.presentation.LoginRoute
import de.geosphere.congregationplaner.auth.presentation.WeakPasswordNotice
import de.geosphere.congregationplaner.home.di.HomeGraph
import de.geosphere.congregationplaner.organization.di.OrganizationGraph
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationRequiredScreen
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelector
import de.geosphere.congregationplaner.organization.presentation.selection.InviteLinkInbox
import de.geosphere.congregationplaner.organization.presentation.selection.NewCongregationScreen
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.presentation.navigation.AppNavigationActions
import de.geosphere.congregationplaner.presentation.navigation.AppNavigationGraph
import de.geosphere.congregationplaner.presentation.navigation.AppRoute
import de.geosphere.congregationplaner.presentation.navigation.AppScaffold
import de.geosphere.congregationplaner.presentation.navigation.rememberGuarded
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.release.di.createReleaseGraph
import de.geosphere.congregationplaner.release.presentation.RequiredUpdateGate
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.ui.overlay.OverlayHost
import de.geosphere.congregationplaner.user.di.LanguageGraph
import de.geosphere.congregationplaner.user.di.ThemeGraph
import de.geosphere.congregationplaner.user.di.UserAccessGraph
import de.geosphere.congregationplaner.user.domain.model.UserAccessState
import de.geosphere.congregationplaner.user.presentation.access.UserAccessGateScreen
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import dev.zacsweers.metro.createGraph

/**
 * Root of the app: language, appearance and minimum version; an app that is too old only shows the way to the update
 * (ADR-0056).
 */
@Composable
fun App() {
    val themeViewModel = remember { createGraph<ThemeGraph>().themeViewModel }
    val theme by themeViewModel.preference.collectAsState()
    val languageViewModel = remember { createGraph<LanguageGraph>().languageViewModel }
    val language by languageViewModel.language.collectAsState()
    val updateViewModel = rememberScopedViewModel { createReleaseGraph().requiredUpdateViewModel }
    val requiredUpdate by updateViewModel.requiredUpdate.collectAsState()
    LaunchedEffect(Unit) {
        FirebaseSupport.initialize()
        updateViewModel.start()
    }
    ProvideAppLocale(language.tag) {
        AppTheme(theme.style, theme.mode) {
            RequiredUpdateGate(requiredUpdate) { AppContent() }
        }
    }
}

/**
 * Sign-in, approval and then the areas, depending on session and user status. Pages and bars lie above everything,
 * also above the sign-in and the navigation bar. When the app is blocked, the ViewModels and their queries end.
 */
@Suppress("LongMethod")
@Composable
private fun AppContent() = OverlayHost {
    val authGraph = remember { createGraph<AuthGraph>() }
    val sessionViewModel = rememberScopedViewModel { authGraph.sessionViewModel }
    val loginViewModel = rememberScopedViewModel { authGraph.loginViewModel }
    val userAccessViewModel = rememberScopedViewModel { createGraph<UserAccessGraph>().userAccessViewModel }
    val selectionViewModel = rememberScopedViewModel { createGraph<OrganizationGraph>().congregationSelectionViewModel }
    val navigationViewModel = rememberScopedViewModel { createGraph<AppNavigationGraph>().appNavigationViewModel }
    val homeViewModel = rememberScopedViewModel { createGraph<HomeGraph>().homeViewModel }
    val authState by sessionViewModel.uiState.collectAsState()
    val loginState by loginViewModel.uiState.collectAsState()
    val selectionState by selectionViewModel.uiState.collectAsState()
    val selectedCongregation = selectionState.activeSelection?.ref
    val newCongregation = selectionState.newCongregation
    val pendingInviteLink by InviteLinkInbox.pendingLink.collectAsState()
    val authUser = authState.user

    LaunchedEffect(Unit) {
        FirebaseSupport.initialize()
        sessionViewModel.onFirebaseInitialized(FirebaseSupport.isReady())
    }

    // A successful sign-in takes over the session; the sign-in starts from the beginning afterwards.
    LaunchedEffect(loginState.signedInUser) {
        val user = loginState.signedInUser ?: return@LaunchedEffect
        sessionViewModel.onSignedIn(user, loginState.globalLogin, loginState.weakPasswordHints)
        loginViewModel.onSignInHandled()
    }

    // An invitation link the app was started with preselects the congregation; it does not replace an existing
    // selection without asking.
    LaunchedEffect(pendingInviteLink) {
        val link = pendingInviteLink ?: return@LaunchedEffect
        selectionViewModel.inviteLink.offer(link)
        InviteLinkInbox.consume()
    }

    // The user data lies below the congregation; without a selected congregation there is no access,
    // except for global admins (ADR-0013).
    LaunchedEffect(authUser, selectedCongregation, authState.globalLogin) {
        if (authUser == null) {
            userAccessViewModel.onSignedOut()
        } else {
            userAccessViewModel.onSignedIn(authUser, selectedCongregation, authState.globalLogin)
        }
    }

    if (authUser == null) {
        LoginRoute(loginViewModel, selectionViewModel, authState.firebaseStatus)
        return@OverlayHost
    }

    val signOut: () -> Unit = {
        sessionViewModel.signOut()
        // The effects below do not run on the login screen, so reset here: the next sign-in starts at home.
        navigationViewModel.onUserChanged(null)
    }

    // The app is usable only after approval; roles control the visible areas.
    val accessState by userAccessViewModel.accessState.collectAsState()
    val adminContacts by userAccessViewModel.adminContacts.collectAsState()
    val currentUser = (accessState as? UserAccessState.Authorized)?.user
    LaunchedEffect(currentUser) { navigationViewModel.onUserChanged(currentUser) }
    LaunchedEffect(currentUser) { homeViewModel.onCurrentUserChanged(currentUser) }
    if (currentUser == null) {
        // Whoever has noted a new congregation creates it as soon as the e-mail address is confirmed.
        if (selectedCongregation == null &&
            newCongregation != null &&
            accessState == UserAccessState.CongregationRequired
        ) {
            NewCongregationScreen(
                draft = newCongregation,
                emailVerified = authState.emailVerified,
                email = authUser.email,
                isCreating = selectionState.isCreating,
                errorMessage = selectionState.errorMessage?.resolve(),
                onCreate = { selectionViewModel.newCongregation.create(authUser) },
                onRefresh = sessionViewModel::refreshEmailVerification,
                onResend = sessionViewModel::resendVerificationEmail,
                onChangeName = selectionViewModel.newCongregation::cancel,
                onSignOut = signOut,
            )
            return@OverlayHost
        }
        // Whoever is already signed in but has not (yet) selected a congregation selects it here.
        if (selectedCongregation == null && accessState == UserAccessState.CongregationRequired) {
            CongregationRequiredScreen(onSignOut = signOut) {
                CongregationSelector(selectionViewModel, selectionState)
            }
            return@OverlayHost
        }
        UserAccessGateScreen(
            state = accessState,
            adminContacts = adminContacts,
            onRefresh = userAccessViewModel::refresh,
            onChangeCongregation = selectionViewModel::clearSelection,
            onSignOut = signOut,
            onConfirmEmail = sessionViewModel::refreshEmailVerification,
            onResendEmail = sessionViewModel::resendVerificationEmail,
        )
        return@OverlayHost
    }

    val navigationState by navigationViewModel.uiState.collectAsState()
    val homeState by homeViewModel.uiState.collectAsState()
    val homeShown = navigationState.backStack.lastOrNull() == AppRoute.Home
    LaunchedEffect(homeShown) { if (homeShown) homeViewModel.onShown() }
    AppScaffold(
        state = navigationState,
        firebaseStatus = authState.firebaseStatus,
        currentUser = currentUser,
        congregation = selectionState.selected,
        home = homeState,
        actions = rememberGuarded(
            AppNavigationActions(
                onSelect = navigationViewModel::select,
                onOpenCongregationSection = navigationViewModel::openCongregationSection,
                onOpenGlobalSection = navigationViewModel::openGlobalSection,
                onOpenTalkHistory = navigationViewModel::openTalkHistory,
                onOpenExternalSpeaker = navigationViewModel::openExternalSpeaker,
                onOpenScheduleDate = navigationViewModel::openScheduleDate,
                onOpenRequestDraft = navigationViewModel::openRequestDraft,
                onOpenRequest = navigationViewModel::openRequest,
                onConsumeRequestTarget = navigationViewModel::consumeRequestTarget,
                onSignOut = signOut,
                onBack = { navigationViewModel.back() },
            ),
        ),
    )
    if (authState.weakPasswordHints.isNotEmpty()) {
        WeakPasswordNotice(authState.weakPasswordHints, sessionViewModel::dismissWeakPasswordNotice)
    }
}
