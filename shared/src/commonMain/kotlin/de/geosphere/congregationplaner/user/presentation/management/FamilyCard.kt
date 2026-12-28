package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.member_family_of
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Family
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import org.jetbrains.compose.resources.stringResource

/** One family in the member list: the contact person first, then the relatives; every person can be opened. */
@Composable
internal fun FamilyCard(family: Family, currentUserId: String?, selectedUid: String?, onSelect: (AppUser) -> Unit) {
    MemberCard {
        Text(
            stringResource(Res.string.member_family_of, family.name),
            style = MaterialTheme.typography.titleSmall,
            color = NightColors.Lavender,
            modifier = Modifier.padding(12.dp).semantics { heading() },
        )
        MemberCardRow(
            family.head,
            familyRole(family.head, isHead = true)?.resolve(),
            currentUserId,
            selectedUid,
            onSelect,
        )
        family.relatives.forEach {
            MemberCardRow(it, familyRole(it, isHead = false)?.resolve(), currentUserId, selectedUid, onSelect)
        }
    }
}

/** The frame of a family or service group in the member list. */
@Composable
internal fun MemberCard(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        Modifier.fillMaxWidth()
            .clip(shape)
            .background(NightColors.Surface)
            .border(1.dp, NightColors.Border, shape),
        content = content,
    )
}

/** A person inside a [MemberCard]; [supportingText] names the place in the family or service group. */
@Composable
internal fun MemberCardRow(
    member: AppUser,
    supportingText: String?,
    currentUserId: String?,
    selectedUid: String?,
    onSelect: (AppUser) -> Unit,
) {
    val selected = member.uid == selectedUid
    HorizontalDivider(color = NightColors.Border)
    Row(
        Modifier.fillMaxWidth()
            .heightIn(min = 48.dp)
            .background(if (selected) NightColors.SurfaceActive else NightColors.Surface)
            .border(1.dp, if (selected) NightColors.Lavender else Color.Transparent)
            .clickable(role = Role.Button) { onSelect(member) }
            .padding(start = 24.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(memberTitle(member, member.uid == currentUserId).resolve(), color = NightColors.OnBackground)
            supportingText?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = NightColors.OnBackgroundMuted)
            }
        }
        memberBadge(member)?.let {
            Text(it.resolve(), style = MaterialTheme.typography.labelMedium, color = NightColors.Gold)
        }
    }
}

private fun previewRelative(uid: String, firstName: String, relation: FamilyRelation, approved: Boolean = true) =
    AppUser(
        uid = uid,
        approved = approved,
        profile = MemberProfile(
            lastName = "Muster",
            firstName = firstName,
            familyHeadId = "1",
            relationToHead = relation,
        ),
    )

internal val previewFamily = Family(
    head = AppUser(uid = "1", approved = true, profile = MemberProfile(lastName = "Muster", firstName = "Max")),
    relatives = listOf(
        previewRelative("2", "Anna", FamilyRelation.SPOUSE),
        previewRelative("3", "Tim", FamilyRelation.CHILD, approved = false),
    ),
)

@ThemePreviews
@Composable
private fun FamilyCardPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        FamilyCard(previewFamily, currentUserId = "1", selectedUid = null, onSelect = {})
        FamilyCard(previewFamily, currentUserId = null, selectedUid = "2", onSelect = {})
    }
}
