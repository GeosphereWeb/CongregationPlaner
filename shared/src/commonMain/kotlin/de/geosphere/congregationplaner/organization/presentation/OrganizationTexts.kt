package de.geosphere.congregationplaner.organization.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_error_email
import congregationplaner.shared.generated.resources.cong_error_horizon
import congregationplaner.shared.generated.resources.cong_error_name_invalid
import congregationplaner.shared.generated.resources.cong_error_name_missing
import congregationplaner.shared.generated.resources.cong_error_name_taken
import congregationplaner.shared.generated.resources.cong_error_name_too_long
import congregationplaner.shared.generated.resources.event_no_permission
import congregationplaner.shared.generated.resources.org_error_has_children
import congregationplaner.shared.generated.resources.org_error_name_missing
import congregationplaner.shared.generated.resources.org_error_name_too_long
import congregationplaner.shared.generated.resources.org_level_branch
import congregationplaner.shared.generated.resources.org_level_circuit
import congregationplaner.shared.generated.resources.org_level_congregation
import congregationplaner.shared.generated.resources.org_level_country
import congregationplaner.shared.generated.resources.org_level_region
import congregationplaner.shared.generated.resources.org_level_subregion
import congregationplaner.shared.generated.resources.org_levels_branch
import congregationplaner.shared.generated.resources.org_levels_circuit
import congregationplaner.shared.generated.resources.org_levels_congregation
import congregationplaner.shared.generated.resources.org_levels_country
import congregationplaner.shared.generated.resources.org_levels_region
import congregationplaner.shared.generated.resources.org_levels_subregion
import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationName
import de.geosphere.congregationplaner.congregation.domain.model.EventHorizon
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.OrgUnitException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.messageOr
import org.jetbrains.compose.resources.StringResource

internal val OrgLevel.labelRes: StringResource
    get() = when (this) {
        OrgLevel.REGION -> Res.string.org_level_region
        OrgLevel.SUBREGION -> Res.string.org_level_subregion
        OrgLevel.BRANCH -> Res.string.org_level_branch
        OrgLevel.COUNTRY -> Res.string.org_level_country
        OrgLevel.CIRCUIT -> Res.string.org_level_circuit
        OrgLevel.CONGREGATION -> Res.string.org_level_congregation
    }

/** Plural of the level for lists, path line and the button to the next level. */
internal val OrgLevel.pluralRes: StringResource
    get() = when (this) {
        OrgLevel.REGION -> Res.string.org_levels_region
        OrgLevel.SUBREGION -> Res.string.org_levels_subregion
        OrgLevel.BRANCH -> Res.string.org_levels_branch
        OrgLevel.COUNTRY -> Res.string.org_levels_country
        OrgLevel.CIRCUIT -> Res.string.org_levels_circuit
        OrgLevel.CONGREGATION -> Res.string.org_levels_congregation
    }

/** The translated text of an organization error; other failures keep their message or get [fallback]. */
internal fun Throwable.organizationMessage(fallback: StringResource): UiText = when (this) {
    is OrgUnitException -> uiText()
    is CongregationException -> uiText()
    else -> messageOr(fallback)
}

private fun OrgUnitException.uiText(): UiText = when (this) {
    is OrgUnitException.MissingName -> UiText(Res.string.org_error_name_missing)
    is OrgUnitException.NameTooLong -> UiText(Res.string.org_error_name_too_long, listOf(OrgUnit.MAX_NAME_LENGTH))
    is OrgUnitException.HasChildren -> UiText(Res.string.org_error_has_children, listOf(name))
}

private fun CongregationException.uiText(): UiText = when (this) {
    is CongregationException.NotAllowed -> UiText(Res.string.event_no_permission)
    is CongregationException.MissingName -> UiText(Res.string.cong_error_name_missing)
    is CongregationException.NameTooLong ->
        UiText(Res.string.cong_error_name_too_long, listOf(CongregationName.MAX_LENGTH))
    is CongregationException.InvalidName -> UiText(Res.string.cong_error_name_invalid)
    is CongregationException.NameTaken -> UiText(Res.string.cong_error_name_taken)
    is CongregationException.InvalidEventHorizon -> UiText(
        Res.string.cong_error_horizon,
        listOf(EventHorizon.Unit.DAYS.max, EventHorizon.Unit.MONTHS.max),
    )
    is CongregationException.EmailNotVerified -> UiText(Res.string.cong_error_email)
}
