package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_family
import congregationplaner.shared.generated.resources.member_head_choice
import congregationplaner.shared.generated.resources.member_head_none
import congregationplaner.shared.generated.resources.member_head_of
import congregationplaner.shared.generated.resources.member_no_family
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.chip.AppFilterChip
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.presentation.labelRes
import org.jetbrains.compose.resources.stringResource

/**
 * Section "family" in the member editor: a head sees their family, everyone else chooses a head and their relation to
 * them.
 */
@Composable
internal fun MemberFamilyFields(
    profile: MemberProfile,
    family: EditorFamily,
    enabled: Boolean,
    onChange: (MemberProfile) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(Res.string.member_family), style = MaterialTheme.typography.labelLarge)
        if (family.isHead) {
            Text(
                stringResource(Res.string.member_head_of, family.relativesText),
                style = MaterialTheme.typography.bodyMedium,
            )
            return@Column
        }
        OptionSelector(
            text = stringResource(
                Res.string.member_head_choice,
                family.head?.label ?: stringResource(Res.string.member_head_none),
            ),
            noneText = stringResource(Res.string.member_no_family),
            options = family.candidates.map { it.uid to it.label },
            enabled = enabled,
        ) { onChange(profile.copy(familyHeadId = it)) }
        family.headPhones.forEach { Text(it.resolve(), style = MaterialTheme.typography.bodyMedium) }
        if (profile.familyHeadId != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FamilyRelation.entries.forEach { relation ->
                    AppFilterChip(
                        selected = profile.relationToHead == relation,
                        onClick = { onChange(profile.copy(relationToHead = relation)) },
                        label = { Text(stringResource(relation.labelRes)) },
                        enabled = enabled,
                    )
                }
            }
        }
    }
}

private val previewHead = AppUser(
    uid = "h",
    profile = MemberProfile(
        lastName = "Muster",
        firstName = "Max",
        mobilePhone = "+49 170 1234567",
        landlinePhone = "+49 30 123456",
    ),
)

@ThemePreviews
@Composable
private fun MemberFamilyFieldsRelativePreview() = PreviewThemeWrapper {
    MemberFamilyFields(
        profile = MemberProfile(familyHeadId = "h", relationToHead = FamilyRelation.SPOUSE),
        family = EditorFamily(head = previewHead, candidates = listOf(previewHead)),
        enabled = true,
        onChange = {},
    )
}

@ThemePreviews
@Composable
private fun MemberFamilyFieldsHeadPreview() = PreviewThemeWrapper {
    MemberFamilyFields(
        profile = MemberProfile(),
        family = EditorFamily(
            relatives = listOf(
                AppUser(uid = "a", profile = MemberProfile(lastName = "Muster", firstName = "Anna")),
                AppUser(uid = "t", profile = MemberProfile(lastName = "Muster", firstName = "Tim")),
            ),
        ),
        enabled = true,
        onChange = {},
    )
}

@ThemePreviews
@Composable
private fun MemberFamilyFieldsDisabledPreview() = PreviewThemeWrapper {
    MemberFamilyFields(profile = MemberProfile(), family = EditorFamily(), enabled = false, onChange = {})
}
