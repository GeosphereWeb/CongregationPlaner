package de.geosphere.congregationplaner.presentation.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.window.core.layout.WindowSizeClass
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.data_sources_area_codes
import congregationplaner.shared.generated.resources.data_sources_title
import congregationplaner.shared.generated.resources.nav_settings
import congregationplaner.shared.generated.resources.sign_out
import de.geosphere.congregationplaner.auth.presentation.SignInMethodsSection
import de.geosphere.congregationplaner.home.presentation.HomeContent
import de.geosphere.congregationplaner.home.presentation.HomeUiState
import de.geosphere.congregationplaner.importer.presentation.ImportSection
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.release.presentation.ReleaseNoticeHost
import de.geosphere.congregationplaner.release.presentation.ReleaseVersionSection
import de.geosphere.congregationplaner.theming.AppTheme
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.ui.appbar.NightTabRow
import de.geosphere.congregationplaner.ui.common.topCutoutInset
import de.geosphere.congregationplaner.ui.overlay.rememberLeave
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.GERMAN_AREA_CODES_STAND
import de.geosphere.congregationplaner.user.presentation.absence.AbsenceSection
import de.geosphere.congregationplaner.user.presentation.language.LanguageSection
import de.geosphere.congregationplaner.user.presentation.profile.MessageTemplatesSection
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfilePart
import de.geosphere.congregationplaner.user.presentation.profile.OwnProfileSection
import de.geosphere.congregationplaner.user.presentation.profile.rememberOwnProfileViewModel
import de.geosphere.congregationplaner.user.presentation.theme.ThemeSection
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * The frame of the signed-in app with the four main areas. The bar is at the bottom on narrow windows and at the side
 * on wide ones; [NavigationSuiteScaffold] decides this from the window size, not from the platform.
 * From medium width on, "Versammlung" and "Globale Verwaltung" show a fixed second column, before that an overview.
 * [congregation] fills the header areas; global admins have none (ADR-0013).
 */
@Composable
fun AppScaffold(
    state: AppNavigationUiState,
    firebaseStatus: StringResource?,
    currentUser: AppUser,
    congregation: SelectedCongregation?,
    home: HomeUiState,
    actions: AppNavigationActions,
) {
    val isWide = currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(
        WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
    )
    val itemColors = nightNavigationItemColors()
    NavigationSuiteScaffold(
        navigationSuiteItems = {
            state.visible.topLevel.forEach { destination ->
                val selected = destination == state.destination
                item(
                    selected = selected,
                    onClick = { actions.onSelect(destination) },
                    icon = { Icon(destination.icon, contentDescription = null) },
                    label = {
                        // One line; on narrow phones with four items the text shrinks instead of breaking.
                        val style = LocalTextStyle.current
                        BasicText(
                            stringResource(destination.navLabel),
                            style = style.copy(
                                color = LocalContentColor.current,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                            autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = style.fontSize),
                        )
                    },
                    colors = itemColors,
                )
            }
        },
        navigationSuiteColors = NavigationSuiteDefaults.colors(
            navigationBarContainerColor = NightColors.NavBar,
            navigationRailContainerColor = NightColors.HeaderTop,
        ),
    ) {
        Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (currentUser.isDemo) DemoModeBanner()
            Box(Modifier.weight(1f).fillMaxWidth()) {
                AppContent(state, firebaseStatus, currentUser, congregation, home, isWide, actions)
            }
        }
    }
}

@Composable
private fun AppContent(
    state: AppNavigationUiState,
    firebaseStatus: StringResource?,
    currentUser: AppUser,
    congregation: SelectedCongregation?,
    home: HomeUiState,
    isWide: Boolean,
    actions: AppNavigationActions,
) {
    AppNavDisplay(state.backStack, onBack = { actions.onBack() }) { route ->
        when (route) {
            AppRoute.Home -> {
                HomeContent(firebaseStatus, congregation, home, state.visible, actions)
                ReleaseNoticeHost()
            }
            AppRoute.Settings -> SettingsContent(currentUser, actions.onSignOut)
            is AppRoute.Congregation -> CongregationArea(
                route = route,
                visible = state.visible,
                requestTarget = state.requestTarget,
                currentUser = currentUser,
                isWide = isWide,
                congregation = congregation,
                pendingApprovals = home.summary.pendingApprovals,
                actions = actions,
            )

            is AppRoute.Global ->
                GlobalArea(route, state.visible, currentUser, isWide, congregation, actions)
        }
    }
}

/** Every way out of the current screen asks first while a form has unsaved changes. */
@Composable
internal fun rememberGuarded(actions: AppNavigationActions): AppNavigationActions {
    val leave = rememberLeave()
    return remember(actions, leave) { actions.guardedBy(leave) }
}

/** Selected: lavender icon in the pill `HeaderBottom`, bold label; otherwise muted. */
@Composable
private fun nightNavigationItemColors() = NavigationSuiteDefaults.itemColors(
    navigationBarItemColors = NavigationBarItemDefaults.colors(
        selectedIconColor = NightColors.Lavender,
        selectedTextColor = NightColors.OnBackground,
        indicatorColor = NightColors.HeaderBottom,
        unselectedIconColor = NightColors.OnBackgroundMuted,
        unselectedTextColor = NightColors.OnBackgroundMuted,
    ),
    navigationRailItemColors = NavigationRailItemDefaults.colors(
        selectedIconColor = NightColors.Lavender,
        selectedTextColor = NightColors.OnBackground,
        indicatorColor = NightColors.HeaderBottom,
        unselectedIconColor = NightColors.OnBackgroundMuted,
        unselectedTextColor = NightColors.OnBackgroundMuted,
    ),
)

/**
 * Fixed header with the heading and "sign out" (exit symbol, right), below it the tabs; the content of a tab scrolls
 * because e.g. the profile is longer than the screen.
 */
@Composable
private fun SettingsContent(currentUser: AppUser, onSignOut: () -> Unit) {
    val tabs = settingsTabs(currentUser)
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val index = selected.coerceIn(tabs.indices)
    val tab = tabs[index]
    // Once for both profile tabs so that unsaved inputs survive switching tabs.
    val profileViewModel = rememberOwnProfileViewModel(currentUser)
    val scrollState = rememberScrollState()
    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth()
                .padding(start = 24.dp, end = 12.dp, top = maxOf(16.dp, topCutoutInset()), bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                stringResource(Res.string.nav_settings),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.weight(1f),
            )
            IconButton(onClick = onSignOut) {
                Icon(logoutIcon, contentDescription = stringResource(Res.string.sign_out), tint = NightColors.Lavender)
            }
        }
        val leave = rememberLeave()
        val tabLabels = tabs.map { stringResource(it.label) }
        NightTabRow(tabLabels, selectedIndex = index, onSelect = { next ->
            if (tab.losesInputOnSwitch) leave { selected = next } else selected = next
        })
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState)
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 24.dp),
        ) {
            val modifier = Modifier.widthIn(max = 480.dp)
            when (tab) {
                SettingsTab.PROFILE ->
                    OwnProfileSection(currentUser, OwnProfilePart.CONTACT, profileViewModel, modifier)
                SettingsTab.EMERGENCY_CONTACTS ->
                    OwnProfileSection(currentUser, OwnProfilePart.EMERGENCY_CONTACTS, profileViewModel, modifier)
                SettingsTab.ABSENCES ->
                    AbsenceSection(currentUser, currentUser.uid, withPersons = true, modifier)
                SettingsTab.MESSAGE_TEMPLATES -> MessageTemplatesSection(currentUser, modifier, scrollState)
                SettingsTab.SIGN_IN -> SignInMethodsSection(modifier)
                SettingsTab.GENERAL -> {
                    ThemeSection(modifier.padding(bottom = 32.dp))
                    LanguageSection(modifier.padding(bottom = 32.dp))
                    ImportSection(currentUser, modifier.padding(bottom = 32.dp))
                    DataSources(modifier.padding(bottom = 32.dp))
                    ReleaseVersionSection(modifier)
                }
            }
        }
    }
}

/** Source credits for included data; the Data Licence Germany requires attribution. */
@Composable
private fun DataSources(modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.data_sources_title), style = MaterialTheme.typography.titleSmall)
        Text(
            stringResource(Res.string.data_sources_area_codes, GERMAN_AREA_CODES_STAND),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// The logout symbol from the Material Symbols (Apache 2.0).
private val logoutIcon = ImageVector.Builder(
    name = "logout",
    defaultWidth = 24.dp,
    defaultHeight = 24.dp,
    viewportWidth = 24f,
    viewportHeight = 24f,
).addPath(
    pathData = addPathNodes(
        "M5,21C4.45,21 3.98,20.8 3.59,20.41C3.2,20.02 3,19.55 3,19V5C3,4.45 3.2,3.98 3.59,3.59C3.98,3.2 " +
            "4.45,3 5,3H12V5H5V19H12V21H5ZM16,17L14.63,15.55L17.18,13H9V11H17.18L14.63,8.45L16,7L21,12L16,17Z",
    ),
    fill = SolidColor(Color.Black),
).build()

private val previewUser = AppUser(
    uid = "preview",
    approved = true,
    roles = setOf(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER),
    isGlobalAdmin = true,
)

private val previewCongregation = SelectedCongregation(
    ref = CongregationRef("emea", "europe", "central", "de", "609a", "berlin-mitte"),
    name = "Berlin-Mitte",
)

private val previewVisible = VisibleNavigation(CongregationSection.entries, GlobalSection.entries)

private val previewOverview = AppNavigationUiState(
    visible = previewVisible,
    backStack = listOf(AppRoute.Home, AppRoute.Congregation()),
)

private fun previewAt(vararg routes: AppRoute) = previewOverview.copy(backStack = listOf(AppRoute.Home, *routes))

private val previewTalkTab =
    previewAt(AppRoute.Congregation(), AppRoute.Congregation(CongregationSection.EXTERNAL_SPEAKERS))

@Composable
private fun ScaffoldPreview(state: AppNavigationUiState) = AppTheme {
    AppScaffold(
        state,
        null,
        previewUser,
        previewCongregation,
        HomeUiState(),
        AppNavigationActions(),
    )
}

@Preview(name = "Handy – Übersicht", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneOverviewPreview() = ScaffoldPreview(previewOverview)

@Preview(name = "Handy – Vortragsplanung mit Tabs", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneTabsPreview() = ScaffoldPreview(previewTalkTab)

@Preview(name = "Handy – Home", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneHomePreview() = ScaffoldPreview(previewAt())

@Preview(name = "Handy – Einstellungen", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneSettingsPreview() = ScaffoldPreview(previewAt(AppRoute.Settings))

@Preview(name = "Handy – nur Vortragsplaner", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneTalkPlannerPreview() = ScaffoldPreview(
    previewOverview.copy(visible = VisibleNavigation(CongregationSection.talkPlanning)),
)

@Preview(name = "Handy – Globale Verwaltung", widthDp = 360, heightDp = 720)
@Composable
fun AppScaffoldPhoneGlobalPreview() = ScaffoldPreview(
    previewAt(AppRoute.Global()),
)

@Preview(name = "Tablet – Planung am Wochenende gewählt", widthDp = 1000, heightDp = 700)
@Composable
fun AppScaffoldTabletPreview() = ScaffoldPreview(
    previewAt(AppRoute.Congregation(), AppRoute.Congregation(CongregationSection.WEEKEND_TALKS)),
)
