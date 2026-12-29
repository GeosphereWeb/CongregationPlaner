package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.layout.AnimatedPane
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffold
import androidx.compose.material3.adaptive.layout.ListDetailPaneScaffoldRole
import androidx.compose.material3.adaptive.layout.PaneAdaptedValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cancel
import congregationplaner.shared.generated.resources.member_access
import congregationplaner.shared.generated.resources.member_add
import congregationplaner.shared.generated.resources.member_add_group
import congregationplaner.shared.generated.resources.member_add_person
import congregationplaner.shared.generated.resources.member_adopt_speakers
import congregationplaner.shared.generated.resources.member_approved
import congregationplaner.shared.generated.resources.member_copied
import congregationplaner.shared.generated.resources.member_copy_link
import congregationplaner.shared.generated.resources.member_demo_hint
import congregationplaner.shared.generated.resources.member_demo_mode
import congregationplaner.shared.generated.resources.member_empty
import congregationplaner.shared.generated.resources.member_invite_hint
import congregationplaner.shared.generated.resources.member_invite_link
import congregationplaner.shared.generated.resources.member_link_person
import congregationplaner.shared.generated.resources.member_lock_own
import congregationplaner.shared.generated.resources.member_member
import congregationplaner.shared.generated.resources.member_remove
import congregationplaner.shared.generated.resources.member_remove_from_congregation
import congregationplaner.shared.generated.resources.member_remove_text
import congregationplaner.shared.generated.resources.member_remove_title
import congregationplaner.shared.generated.resources.member_roles
import congregationplaner.shared.generated.resources.member_screen_title
import congregationplaner.shared.generated.resources.member_select
import congregationplaner.shared.generated.resources.member_waiting
import congregationplaner.shared.generated.resources.ok
import de.geosphere.congregationplaner.presentation.components.rememberListDetailNavigation
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.DangerButton
import de.geosphere.congregationplaner.ui.button.FabClearance
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.button.SpeedDialFab
import de.geosphere.congregationplaner.ui.button.SpeedDialFabEdgePadding
import de.geosphere.congregationplaner.ui.button.SpeedDialItem
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.ui.common.EmptyState
import de.geosphere.congregationplaner.ui.common.ErrorBanner
import de.geosphere.congregationplaner.ui.common.LoadingState
import de.geosphere.congregationplaner.ui.common.NoPermissionState
import de.geosphere.congregationplaner.ui.field.AppSwitch
import de.geosphere.congregationplaner.ui.form.EditorBottomBar
import de.geosphere.congregationplaner.ui.list.CollapsingHeaderColumn
import de.geosphere.congregationplaner.ui.overlay.ConfirmBar
import de.geosphere.congregationplaner.ui.overlay.rememberFormLeave
import de.geosphere.congregationplaner.ui.overlay.rememberLeave
import de.geosphere.congregationplaner.ui.pane.DetailPane
import de.geosphere.congregationplaner.ui.pane.DetailPlaceholder
import de.geosphere.congregationplaner.ui.pane.ListPaneHeader
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.presentation.absence.AbsenceSection
import de.geosphere.congregationplaner.user.presentation.labelRes
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

/** Callbacks of the user management; bundled so that the composables keep manageable signatures. */
internal data class UserManagementActions(
    val onShowList: (MemberListView) -> Unit = {},
    val onApprovedChange: (AppUser, Boolean) -> Unit = { _, _ -> },
    val onDemoChange: (AppUser, Boolean) -> Unit = { _, _ -> },
    val onToggleRole: (AppUser, CongregationRole) -> Unit = { _, _ -> },
    val onRemove: (AppUser) -> Unit = {},
    val onEditProfile: (AppUser) -> Unit = {},
    val onAddMemberWithoutAccount: () -> Unit = {},
    val onEditorChange: (MemberProfile) -> Unit = {},
    val onTalksChange: (String) -> Unit = {},
    val onSaveProfile: () -> Unit = {},
    val onCancelEditing: () -> Unit = {},
    val onDiscardChanges: () -> Unit = {},
    val onDismissError: () -> Unit = {},
    val transfer: MemberTransferActions = MemberTransferActions(),
    val groups: ServiceGroupActions = ServiceGroupActions(),
)

/** Callbacks for taking over speakers and linking accounts. */
internal data class MemberTransferActions(
    val onOpenAdopt: () -> Unit = {},
    val onToggleSpeaker: (String) -> Unit = {},
    val onFilterCongregation: (String?) -> Unit = {},
    val onAdopt: () -> Unit = {},
    val onCloseAdopt: () -> Unit = {},
    val onOpenLink: (AppUser) -> Unit = {},
    val onSelectPerson: (String) -> Unit = {},
    val onLink: () -> Unit = {},
    val onCloseLink: () -> Unit = {},
)

/** Callbacks of the page of a service group. */
internal data class ServiceGroupActions(
    val onAdd: () -> Unit = {},
    val onEdit: (ServiceGroup) -> Unit = {},
    val onRename: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onDelete: () -> Unit = {},
    val onClose: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)

@Composable
fun UserManagementScreen(viewModel: UserManagementViewModel, currentUser: AppUser, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsState()
    val editor = state.editor
    val leave = rememberFormLeave(editor?.isDirty == true)
    UserManagementContent(
        state = state,
        modifier = modifier,
        absences = { memberId -> AbsenceSection(currentUser, memberId, withPersons = false) },
        actions = UserManagementActions(
            onShowList = viewModel::showList,
            onApprovedChange = viewModel.access::setApproved,
            onDemoChange = viewModel.access::setDemo,
            onToggleRole = viewModel.access::toggleRole,
            onRemove = viewModel.access::remove,
            onEditProfile = { member -> leave { viewModel.editor.edit(member) } },
            onAddMemberWithoutAccount = { leave(viewModel.editor::add) },
            onEditorChange = viewModel.editor::update,
            onTalksChange = viewModel.editor::updateTalks,
            onSaveProfile = viewModel.editor::save,
            onCancelEditing = viewModel.editor::cancel,
            onDiscardChanges = viewModel.editor::discard,
            onDismissError = viewModel::dismissError,
            transfer = MemberTransferActions(
                onOpenAdopt = viewModel.transfer::openAdopt,
                onToggleSpeaker = viewModel.transfer::toggleSpeaker,
                onFilterCongregation = viewModel.transfer::filterCongregation,
                onAdopt = viewModel.transfer::adopt,
                onCloseAdopt = viewModel.transfer::closeAdopt,
                onOpenLink = viewModel.transfer::openLink,
                onSelectPerson = viewModel.transfer::selectPerson,
                onLink = viewModel.transfer::link,
                onCloseLink = viewModel.transfer::closeLink,
            ),
            groups = ServiceGroupActions(
                onAdd = viewModel.groups::add,
                onEdit = viewModel.groups::edit,
                onRename = viewModel.groups::rename,
                onSave = viewModel.groups::save,
                onDelete = viewModel.groups::delete,
                onClose = viewModel.groups::close,
                onDismissError = viewModel::dismissError,
            ),
        ),
    )
}

@Composable
@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Suppress("LongMethod")
internal fun UserManagementContent(
    state: UserManagementUiState,
    actions: UserManagementActions,
    modifier: Modifier = Modifier,
    /** The absences of the selected member; a slot because they have their own ViewModel. */
    absences: @Composable (memberId: String) -> Unit = {},
) {
    val editor = state.editor
    val leaveDetail = rememberLeave()
    // Saving the profile must not drop absence dates that are entered but not saved (ADR-0050).
    val navigator = rememberListDetailNavigation(
        state,
        onClose = actions.onCancelEditing,
        onSaved = { leaveDetail(actions.onCancelEditing) },
    )
    val singlePane = navigator.scaffoldDirective.maxHorizontalPartitions == 1
    val onCancelEditing = if (singlePane) actions.onCancelEditing else actions.onDiscardChanges
    val listState = rememberLazyListState()
    var memberToRemove by remember { mutableStateOf<AppUser?>(null) }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ListPaneHeader(stringResource(Res.string.member_screen_title))
        if (!state.canManage) {
            NoPermissionState()
            return@Column
        }

        state.errorMessage?.let { message ->
            ErrorBanner(message.resolve(), actions.onDismissError)
        }
        state.infoMessage?.let { message ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(message.resolve(), color = NightColors.Mint, modifier = Modifier.weight(1f))
                TextButton(onClick = actions.onDismissError) { Text(stringResource(Res.string.ok)) }
            }
        }
        state.adoptDialog?.let { dialog ->
            AdoptSpeakersDialog(
                dialog = dialog,
                onToggle = actions.transfer.onToggleSpeaker,
                onFilter = actions.transfer.onFilterCongregation,
                onConfirm = actions.transfer.onAdopt,
                onDismiss = actions.transfer.onCloseAdopt,
            )
        }
        state.linkDialog?.let { dialog ->
            LinkAccountDialog(
                dialog = dialog,
                candidates = state.linkCandidates,
                onSelect = actions.transfer.onSelectPerson,
                onConfirm = actions.transfer.onLink,
                onDismiss = actions.transfer.onCloseLink,
            )
        }
        state.groupEditor?.let { group ->
            ServiceGroupPage(
                group,
                state.groupEditorMemberCount,
                state.isSaving,
                state.errorMessage?.resolve(),
                actions.groups,
            )
        }
        memberToRemove?.let { member ->
            ConfirmBar(
                title = stringResource(Res.string.member_remove_title),
                message = stringResource(Res.string.member_remove_text, member.label),
                confirmText = stringResource(Res.string.member_remove),
                onConfirm = {
                    actions.onRemove(member)
                    memberToRemove = null
                },
                onDismiss = { memberToRemove = null },
                isDangerous = true,
                enabled = !state.isSaving && member.uid !in state.busyMemberIds,
            )
        }

        if (state.isLoading) {
            LoadingState()
            return@Column
        }

        CollapsingHeaderColumn(
            listState = listState,
            header = { state.inviteLink?.let { link -> InviteLinkCard(link) } },
            modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
            ListDetailPaneScaffold(
                directive = navigator.scaffoldDirective,
                scaffoldState = navigator.scaffoldState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                listPane = {
                    AnimatedPane {
                        Box(Modifier.fillMaxSize()) {
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                // Space below the last member so that the FAB does not cover it.
                                contentPadding = PaddingValues(bottom = FabClearance),
                            ) {
                                item(key = "list-view") { ListViewChips(state.listView, actions.onShowList) }
                                if (state.members.isEmpty()) {
                                    item { EmptyState(stringResource(Res.string.member_empty)) }
                                }
                                memberItems(state, actions.groups.onEdit, actions.onEditProfile)
                            }
                            SpeedDialFab(
                                items = listOfNotNull(
                                    SpeedDialItem(
                                        stringResource(Res.string.member_add_person),
                                        actions.onAddMemberWithoutAccount,
                                    ),
                                    SpeedDialItem(
                                        stringResource(Res.string.member_adopt_speakers),
                                        actions.transfer.onOpenAdopt,
                                    )
                                        .takeIf { state.canTransfer },
                                    SpeedDialItem(stringResource(Res.string.member_add_group), actions.groups.onAdd),
                                ),
                                contentDescription = stringResource(Res.string.member_add),
                                enabled = !state.isSaving,
                                modifier = Modifier.align(Alignment.BottomEnd).padding(SpeedDialFabEdgePadding),
                            )
                        }
                    }
                },
                detailPane = {
                    AnimatedPane {
                        DetailPane(
                            showBack = navigator.scaffoldValue[ListDetailPaneScaffoldRole.List] ==
                                PaneAdaptedValue.Hidden,
                            onBack = actions.onCancelEditing,
                            backEnabled = !state.isSaving,
                            title = stringResource(Res.string.member_member),
                            bottomBar = editor?.let {
                                {
                                    EditorBottomBar(
                                        isSaving = state.isSaving,
                                        saveEnabled = it.isDirty,
                                        onSave = actions.onSaveProfile,
                                        onDiscard = onCancelEditing,
                                        discardText = stringResource(Res.string.cancel),
                                    )
                                }
                            },
                        ) {
                            if (editor != null) {
                                val member = state.selectedMember
                                val isBusy = member?.uid in state.busyMemberIds
                                if (member != null && member.hasAccount) {
                                    MemberAccessCard(member, state.permissionsOf(member), isBusy, actions)
                                }
                                if (member != null && state.canLink(member)) {
                                    SecondaryButton(
                                        text = stringResource(Res.string.member_link_person),
                                        onClick = { actions.transfer.onOpenLink(member) },
                                        enabled = !isBusy && !state.isSaving,
                                    )
                                }
                                MemberEditor(
                                    editor = editor,
                                    isSaving = state.isSaving,
                                    onChange = actions.onEditorChange,
                                    onTalksChange = actions.onTalksChange,
                                    family = state.editorFamily,
                                    talks = state.talks,
                                    serviceGroups = state.serviceGroups,
                                )
                                if (member != null && state.canManage) absences(member.uid)
                                if (member != null && state.permissionsOf(member).canEdit) {
                                    DangerButton(
                                        text = stringResource(Res.string.member_remove_from_congregation),
                                        onClick = { memberToRemove = member },
                                        enabled = !isBusy && !state.isSaving,
                                    )
                                }
                            } else {
                                DetailPlaceholder(stringResource(Res.string.member_select))
                            }
                        }
                    }
                },
            )
        }
    }
}

/** Area with border and radius 8 like the other cards; basis for invitation and access. */
@Composable
private fun DesignCard(
    containerColor: Color = NightColors.Surface,
    borderColor: Color = NightColors.Border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(containerColor, shape)
            .border(1.dp, borderColor, shape)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun InviteLinkCard(link: String) {
    // Blue like an info area so that the area does not blur into the members below.
    DesignCard(containerColor = NightColors.SkyContainer, borderColor = NightColors.SkyBorder) {
        Text(
            stringResource(Res.string.member_invite_link),
            style = MaterialTheme.typography.titleSmall,
            color = NightColors.Sky,
        )
        Text(
            stringResource(Res.string.member_invite_hint),
            style = MaterialTheme.typography.bodySmall,
            color = NightColors.OnBackgroundMuted,
        )
        // The link itself stays invisible; it is only copied to the clipboard via the button.
        CopyLinkButton(link)
    }
}

// Setting text cross-platform is only possible via LocalClipboardManager; ClipEntry is platform-specific.
@Suppress("DEPRECATION")
@Composable
private fun CopyLinkButton(link: String) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember(link) { mutableStateOf(false) }
    LaunchedEffect(copied) {
        if (copied) {
            delay(COPIED_FEEDBACK_MILLIS)
            copied = false
        }
    }
    SecondaryButton(
        text = if (copied) stringResource(Res.string.member_copied) else stringResource(Res.string.member_copy_link),
        onClick = {
            clipboardManager.setText(AnnotatedString(link))
            copied = true
        },
        height = 44.dp,
    )
}

private const val COPIED_FEEDBACK_MILLIS = 2_000L

/** Approval and roles in the detail; both take effect immediately, without "save". */
@Composable
private fun MemberAccessCard(
    member: AppUser,
    permissions: MemberPermissions,
    isBusy: Boolean,
    actions: UserManagementActions,
) {
    DesignCard {
        Text(
            stringResource(Res.string.member_access),
            style = MaterialTheme.typography.titleSmall,
            color = NightColors.OnBackground,
        )
        memberLoginEmail(member)?.let { Text(it.resolve(), color = NightColors.OnBackgroundBody) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (member.approved) {
                    stringResource(
                        Res.string.member_approved,
                    )
                } else {
                    stringResource(Res.string.member_waiting)
                },
                modifier = Modifier.weight(1f),
                color = NightColors.OnBackgroundBody,
            )
            AppSwitch(
                checked = member.approved,
                onCheckedChange = { actions.onApprovedChange(member, it) },
                enabled = permissions.canEdit && !isBusy,
            )
        }
        if (member.hasAccount) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(Res.string.member_demo_mode), color = NightColors.OnBackgroundBody)
                    Text(
                        stringResource(Res.string.member_demo_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = NightColors.OnBackgroundMuted,
                    )
                }
                AppSwitch(
                    checked = member.isDemo,
                    onCheckedChange = { actions.onDemoChange(member, it) },
                    enabled = permissions.canEdit && !isBusy,
                )
            }
        }
        AccessSettings(member, permissions, isBusy, actions)
    }
}

@Composable
private fun AccessSettings(
    member: AppUser,
    permissions: MemberPermissions,
    isBusy: Boolean,
    actions: UserManagementActions,
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(Res.string.member_roles),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.align(Alignment.CenterVertically),
        )
        CongregationRole.entries.forEach { role ->
            AppFilterChip(
                selected = role in member.roles,
                onClick = { actions.onToggleRole(member, role) },
                label = { Text(stringResource(role.labelRes)) },
                enabled = role in permissions.toggleableRoles && !isBusy,
            )
        }
    }
    permissions.adminRoleLockReason?.let { reason ->
        Text(reason.resolve(), style = MaterialTheme.typography.bodySmall)
    }
}

@ThemePreviews
@Composable
private fun UserManagementPreview() = PreviewThemeWrapper {
    UserManagementContent(
        state = UserManagementUiState(
            members = listOf(
                AppUser(uid = "1", email = "neu@congregationplaner.de"),
                AppUser(
                    uid = "2",
                    displayName = "Admin",
                    approved = true,
                    roles = setOf(CongregationRole.CONGREGATION_ADMIN, CongregationRole.TALK_PLANNER),
                    profile = MemberProfile(
                        lastName = "Muster",
                        firstName = "Max",
                        gender = Gender.MALE,
                        baptized = true,
                        appointment = Appointment.ELDER,
                        mobilePhone = "+49 170 1234567",
                    ),
                ),
                AppUser(
                    uid = "4",
                    approved = true,
                    isDemo = true,
                    roles = setOf(CongregationRole.TALK_PLANNER),
                    profile = MemberProfile(lastName = "Gast", firstName = "Jonas", gender = Gender.MALE),
                ),
                AppUser(
                    uid = "3",
                    hasAccount = false,
                    profile = MemberProfile(lastName = "Muster", firstName = "Lena", gender = Gender.FEMALE),
                ),
            ),
            currentUserId = "2",
            inviteLink = "congregationplaner://join/region/EMEA/subregion/europe/branch/central-europe/country/de/" +
                "circuit/609a/congregation/berlin-mitte",
            isLoading = false,
            canManage = true,
            memberPermissions = mapOf(
                "1" to MemberPermissions(canEdit = true, canEditProfile = true),
                "2" to MemberPermissions(
                    canEditProfile = true,
                    toggleableRoles = CongregationRole.entries.toSet() - CongregationRole.CONGREGATION_ADMIN,
                    adminRoleLockReason = UiText(Res.string.member_lock_own),
                ),
                "3" to MemberPermissions(canEdit = true, canEditProfile = true),
                "4" to MemberPermissions(canEdit = true, canEditProfile = true),
            ),
        ),
        actions = UserManagementActions(),
    )
}

@ThemePreviews
@Composable
private fun UserManagementFamiliesPreview() = PreviewThemeWrapper {
    UserManagementContent(
        state = UserManagementUiState(
            members = listOf(AppUser(uid = "9", email = "neu@example.com"), previewFamily.head) +
                previewFamily.relatives,
            listView = MemberListView.FAMILIES,
            isLoading = false,
            canManage = true,
        ),
        actions = UserManagementActions(),
    )
}

@ThemePreviews
@Composable
private fun MemberAccessCardPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val member = AppUser(uid = "4", email = "gast@example.com", approved = true, isDemo = true)
        MemberAccessCard(member, MemberPermissions(canEdit = true), isBusy = false, UserManagementActions())
        MemberAccessCard(member.copy(isDemo = false), MemberPermissions(), isBusy = false, UserManagementActions())
    }
}
