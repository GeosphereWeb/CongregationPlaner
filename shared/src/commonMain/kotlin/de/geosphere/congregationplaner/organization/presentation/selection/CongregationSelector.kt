package de.geosphere.congregationplaner.organization.presentation.selection

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cancel
import congregationplaner.shared.generated.resources.select_apply_link
import congregationplaner.shared.generated.resources.select_back
import congregationplaner.shared.generated.resources.select_change
import congregationplaner.shared.generated.resources.select_checking
import congregationplaner.shared.generated.resources.select_circuit_value
import congregationplaner.shared.generated.resources.select_invite_label
import congregationplaner.shared.generated.resources.select_label
import congregationplaner.shared.generated.resources.select_missing
import congregationplaner.shared.generated.resources.select_new_hint
import congregationplaner.shared.generated.resources.select_new_label
import congregationplaner.shared.generated.resources.select_new_name
import congregationplaner.shared.generated.resources.select_new_placeholder
import congregationplaner.shared.generated.resources.select_next
import congregationplaner.shared.generated.resources.select_or_invite
import congregationplaner.shared.generated.resources.select_paste
import congregationplaner.shared.generated.resources.select_reload
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.presentation.labelRes
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.NightPhonePreview
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.theming.nightTextStyle
import de.geosphere.congregationplaner.ui.button.PrimaryButton
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.ui.field.FieldBox
import de.geosphere.congregationplaner.ui.org.OrgLevelRow
import de.geosphere.congregationplaner.ui.org.OrgLevelStatus
import org.jetbrains.compose.resources.stringResource

/**
 * Selection of the congregation in the sign-in: either level by level (region → … → congregation) or via an invitation
 * link of the congregation admin.
 */
@Composable
@Suppress("LongParameterList", "DEPRECATION", "LongMethod", "MagicNumber")
internal fun CongregationSelector(
    state: CongregationSelectionUiState,
    onStartPicking: () -> Unit,
    onCancelPicking: () -> Unit,
    onSelectUnit: (OrgLevel, String) -> Unit,
    onInviteLinkChange: (String) -> Unit,
    onApplyInviteLink: () -> Unit,
    onPasteInviteLink: (String?) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onStartNewCongregation: () -> Unit = {},
    onNewCongregationNameChange: (String) -> Unit = {},
    onConfirmNewCongregation: () -> Unit = {},
    onEditNewCongregation: () -> Unit = {},
    onCancelNewCongregation: () -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        val selected = state.selected
        if (selected != null && !state.isPicking) {
            SelectedCongregationCard(
                stringResource(Res.string.select_label),
                selected.displayName,
                selected.circuitDisplayName,
                onStartPicking,
            )
            return@Column
        }
        val draft = state.newCongregation
        if (draft != null) {
            NewCongregationStep(
                draft = draft,
                isReady = state.isNewCongregationReady,
                onNameChange = onNewCongregationNameChange,
                onConfirm = onConfirmNewCongregation,
                onEdit = onEditNewCongregation,
                onBack = onCancelNewCongregation,
            )
            return@Column
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            state.levels.forEach { level ->
                OrgLevelDropdown(selection = level, onSelect = { unitId -> onSelectUnit(level.level, unitId) })
            }
        }

        if (state.canStartNewCongregation) {
            SecondaryButton(
                stringResource(Res.string.select_missing),
                onStartNewCongregation,
                Modifier.fillMaxWidth(),
                outlined = false,
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = NightColors.Border)
            Text(
                stringResource(Res.string.select_or_invite),
                style = nightTextStyle(13.sp, FontWeight.Medium, NightColors.OnBackgroundMuted),
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = NightColors.Border)
        }
        FieldBox(
            label = stringResource(Res.string.select_invite_label),
            value = state.inviteLinkInput,
            onValueChange = onInviteLinkChange,
            placeholder = "${CongregationRef.INVITE_LINK_PREFIX}…",
            monospace = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
        )
        val clipboardManager = LocalClipboardManager.current
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton(
                text = if (state.isResolvingLink) {
                    stringResource(
                        Res.string.select_checking,
                    )
                } else {
                    stringResource(Res.string.select_apply_link)
                },
                onClick = onApplyInviteLink,
                modifier = Modifier.weight(1f),
                enabled = state.canApplyInviteLink,
                height = 48.dp,
            )
            SecondaryButton(
                text = stringResource(Res.string.select_paste),
                onClick = { onPasteInviteLink(clipboardManager.getText()?.text) },
                enabled = !state.isResolvingLink,
                contentColor = NightColors.Lavender,
                height = 48.dp,
            )
        }
        if (selected != null) {
            SecondaryButton(
                stringResource(Res.string.cancel),
                onCancelPicking,
                Modifier.fillMaxWidth(),
                outlined = false,
            )
        }

        state.errorMessage?.let { message ->
            Text(message.resolve(), style = nightTextStyle(14.sp, color = NightColors.Coral))
            SecondaryButton(
                stringResource(Res.string.select_reload),
                onRetry,
                Modifier.fillMaxWidth(),
                outlined = false,
            )
        }
    }
}

/**
 * Separate step for a new congregation: only the name, without level selection and invitation link. The name is only
 * noted here; creating happens after sign-in with a confirmed e-mail address. After "Weiter" a card stays.
 */
@Composable
private fun NewCongregationStep(
    draft: NewCongregationDraft,
    isReady: Boolean,
    onNameChange: (String) -> Unit,
    onConfirm: () -> Unit,
    onEdit: () -> Unit,
    onBack: () -> Unit,
) {
    if (draft.confirmed && isReady) {
        SelectedCongregationCard(stringResource(Res.string.select_new_label), draft.name, draft.circuitName, onEdit)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FieldBox(
            label = stringResource(Res.string.select_new_name),
            value = draft.name,
            onValueChange = onNameChange,
            placeholder = stringResource(Res.string.select_new_placeholder),
        )
        Text(
            stringResource(Res.string.select_new_hint),
            style = nightTextStyle(13.sp, color = NightColors.OnBackgroundMuted),
        )
        PrimaryButton(
            text = stringResource(Res.string.select_next),
            onClick = onConfirm,
            modifier = Modifier.fillMaxWidth(),
            enabled = isReady,
            height = 48.dp,
        )
        SecondaryButton(stringResource(Res.string.select_back), onBack, Modifier.fillMaxWidth(), outlined = false)
    }
}

/** Selected congregation with circuit and the option to change it. */
@Composable
@Suppress("MagicNumber")
private fun SelectedCongregationCard(label: String, name: String, circuitName: String, onChange: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier.fillMaxWidth().background(NightColors.Surface, shape)
            .border(1.dp, NightColors.Border, shape).padding(start = 16.dp, top = 10.dp, end = 6.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                label,
                style = nightTextStyle(
                    11.sp,
                    color = NightColors.OnBackgroundMuted,
                    monospace = true,
                    letterSpacing = 0.88.sp,
                ),
            )
            Row {
                Text(name, style = nightTextStyle(16.sp, FontWeight.Bold))
                Text(
                    " · " + stringResource(Res.string.select_circuit_value, circuitName),
                    style = nightTextStyle(16.sp, color = NightColors.OnBackgroundMuted),
                )
            }
        }
        SecondaryButton(stringResource(Res.string.select_change), onChange, outlined = false)
    }
}

@Composable
private fun OrgLevelDropdown(selection: OrgLevelSelection, onSelect: (String) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val status = when {
        selection.isLoading -> OrgLevelStatus.Loading
        selection.selectedUnit != null -> OrgLevelStatus.Done
        else -> OrgLevelStatus.Active
    }
    Box {
        OrgLevelRow(
            label = stringResource(selection.level.labelRes),
            value = selection.selectedUnit?.displayName,
            status = status,
            onClick = { expanded = true },
            enabled = !selection.isLoading && selection.options.isNotEmpty(),
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(NightColors.Surface),
        ) {
            selection.options.forEach { unit ->
                DropdownMenuItem(
                    text = { Text(unit.displayName, style = nightTextStyle(15.sp, FontWeight.Medium)) },
                    onClick = {
                        expanded = false
                        onSelect(unit.id)
                    },
                )
            }
        }
    }
}

/** Connects the [CongregationSelector] with its ViewModel. */
@Composable
internal fun CongregationSelector(
    viewModel: CongregationSelectionViewModel,
    state: CongregationSelectionUiState,
    modifier: Modifier = Modifier,
) {
    CongregationSelector(
        state = state,
        onStartPicking = viewModel::startPicking,
        onCancelPicking = viewModel::cancelPicking,
        onSelectUnit = viewModel::selectUnit,
        onInviteLinkChange = viewModel.inviteLink::change,
        onApplyInviteLink = { viewModel.inviteLink.applyLink() },
        onPasteInviteLink = viewModel.inviteLink::paste,
        onRetry = viewModel::retry,
        modifier = modifier,
        onStartNewCongregation = viewModel.newCongregation::start,
        onNewCongregationNameChange = viewModel.newCongregation::changeName,
        onConfirmNewCongregation = viewModel.newCongregation::confirm,
        onEditNewCongregation = viewModel.newCongregation::edit,
        onCancelNewCongregation = viewModel.newCongregation::cancel,
    )
}

@Composable
private fun SelectorPreview(state: CongregationSelectionUiState) = NightPhonePreview {
    Box(Modifier.padding(24.dp).size(342.dp, 520.dp)) {
        CongregationSelector(
            state = state,
            onStartPicking = {},
            onCancelPicking = {},
            onSelectUnit = { _, _ -> },
            onInviteLinkChange = {},
            onApplyInviteLink = {},
            onPasteInviteLink = {},
            onRetry = {},
        )
    }
}

/** Selection in progress: finished levels with check mark, the next one still loading. */
@ThemePreviews
@Composable
private fun CongregationSelectorPickingPreview() = SelectorPreview(
    CongregationSelectionUiState(
        levels = listOf(
            OrgLevelSelection(OrgLevel.REGION, listOf(OrgUnit("EMEA")), selectedId = "EMEA"),
            OrgLevelSelection(OrgLevel.SUBREGION, listOf(OrgUnit("europe", "Europa")), selectedId = "europe"),
            OrgLevelSelection(OrgLevel.BRANCH, isLoading = true),
        ),
    ),
)

/** Congregation selected. */
@ThemePreviews
@Composable
private fun CongregationSelectorSelectedPreview() = SelectorPreview(
    CongregationSelectionUiState(
        selected = SelectedCongregation(
            CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin-mitte"),
            "Berlin-Mitte",
        ),
    ),
)
