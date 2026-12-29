package de.geosphere.congregationplaner.presentation.text

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_error_assigned
import congregationplaner.shared.generated.resources.absence_error_not_allowed
import congregationplaner.shared.generated.resources.absence_error_range
import congregationplaner.shared.generated.resources.announce_invalid
import congregationplaner.shared.generated.resources.announce_not_allowed
import congregationplaner.shared.generated.resources.demo_mode_refused
import congregationplaner.shared.generated.resources.directory_error_circuit
import congregationplaner.shared.generated.resources.directory_error_circuit_used
import congregationplaner.shared.generated.resources.directory_error_congregation
import congregationplaner.shared.generated.resources.directory_error_congregation_used
import congregationplaner.shared.generated.resources.directory_error_not_allowed
import congregationplaner.shared.generated.resources.directory_error_speaker
import congregationplaner.shared.generated.resources.event_no_permission
import congregationplaner.shared.generated.resources.problem_group_failed
import congregationplaner.shared.generated.resources.problem_invalid_xml
import congregationplaner.shared.generated.resources.problem_needs_app
import congregationplaner.shared.generated.resources.problem_no_country
import congregationplaner.shared.generated.resources.problem_no_sheet
import congregationplaner.shared.generated.resources.problem_not_xlsx
import congregationplaner.shared.generated.resources.problem_open_failed
import congregationplaner.shared.generated.resources.problem_save_failed
import congregationplaner.shared.generated.resources.problem_sheet_missing
import congregationplaner.shared.generated.resources.release_error_https
import congregationplaner.shared.generated.resources.release_error_not_allowed
import congregationplaner.shared.generated.resources.release_error_too_new
import congregationplaner.shared.generated.resources.release_error_url_long
import congregationplaner.shared.generated.resources.release_error_version
import congregationplaner.shared.generated.resources.save_failed
import congregationplaner.shared.generated.resources.server_offline
import congregationplaner.shared.generated.resources.template_error_invalid
import congregationplaner.shared.generated.resources.template_error_not_allowed
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.auth.presentation.authMessage
import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.event.domain.model.EventTypeException
import de.geosphere.congregationplaner.event.domain.model.SpecialEventException
import de.geosphere.congregationplaner.event.presentation.eventMessage
import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.firestore.FirestoreUnavailableException
import de.geosphere.congregationplaner.importer.domain.usecase.MissingImportCountryException
import de.geosphere.congregationplaner.notification.domain.model.NotificationException
import de.geosphere.congregationplaner.organization.domain.model.OrgUnitException
import de.geosphere.congregationplaner.organization.domain.usecase.MissingPermissionException
import de.geosphere.congregationplaner.organization.presentation.organizationMessage
import de.geosphere.congregationplaner.problem.LocalProblem
import de.geosphere.congregationplaner.problem.LocalProblemException
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirementException
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectoryException
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.presentation.reference.uiText
import de.geosphere.congregationplaner.talk.presentation.schedule.uiText
import de.geosphere.congregationplaner.user.domain.model.AbsenceException
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.model.MessageTemplateException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import de.geosphere.congregationplaner.user.presentation.memberMessage

/** The translated text of a failure that can reach several screens, or `null` for an unknown one. */
internal fun Throwable.knownText(): UiText? = domainText() ?: when (this) {
    is MissingPermissionException -> UiText(Res.string.event_no_permission)
    is DemoModeException -> UiText(Res.string.demo_mode_refused)
    is FirestoreUnavailableException -> UiText(Res.string.server_offline)
    is MissingImportCountryException -> UiText(Res.string.problem_no_country)
    is LocalProblemException -> text()
    is MemberProfileException -> memberMessage(Res.string.save_failed)
    is MessageTemplateException -> text()
    is AbsenceException -> text()
    is ExternalDirectoryException -> text()
    is NotificationException -> text()
    is ReleaseRequirementException -> text()
    else -> null
}

/** Errors that have a mapper of their own next to their screens. */
private fun Throwable.domainText(): UiText? = when (this) {
    is AuthException -> authMessage(Res.string.save_failed)
    is EventTypeException, is SpecialEventException -> eventMessage(Res.string.save_failed)
    is OrgUnitException, is CongregationException -> organizationMessage(Res.string.save_failed)
    is ServiceGroupException -> memberMessage(Res.string.save_failed)
    is TalkScheduleException -> uiText()
    is TalkReferenceException -> uiText()
    else -> null
}

private fun LocalProblemException.text(): UiText = when (problem) {
    LocalProblem.SHEET_MISSING -> UiText(Res.string.problem_sheet_missing, listOf(detail))
    LocalProblem.NOT_XLSX -> UiText(Res.string.problem_not_xlsx, listOf(detail))
    LocalProblem.NO_SHEET -> UiText(Res.string.problem_no_sheet)
    LocalProblem.INVALID_XML -> UiText(Res.string.problem_invalid_xml)
    LocalProblem.OPEN_FAILED -> UiText(Res.string.problem_open_failed)
    LocalProblem.SAVE_FAILED -> UiText(Res.string.problem_save_failed)
    LocalProblem.NEEDS_APP -> UiText(Res.string.problem_needs_app)
    LocalProblem.GROUP_FAILED -> UiText(Res.string.problem_group_failed)
}

private fun MessageTemplateException.text(): UiText = when (this) {
    is MessageTemplateException.NotAllowed -> UiText(Res.string.template_error_not_allowed)
    is MessageTemplateException.Invalid -> UiText(
        Res.string.template_error_invalid,
        listOf(MessageTemplate.MAX_TEMPLATES, MessageTemplate.MAX_NAME_LENGTH, MessageTemplate.MAX_TEXT_LENGTH),
    )
}

private fun AbsenceException.text(): UiText = when (this) {
    is AbsenceException.NotAllowed -> UiText(Res.string.absence_error_not_allowed)
    is AbsenceException.InvalidRange -> UiText(Res.string.absence_error_range)
    is AbsenceException.Assigned -> UiText(Res.string.absence_error_assigned)
}

private fun ExternalDirectoryException.text(): UiText = when (this) {
    is ExternalDirectoryException.NotAllowed -> UiText(Res.string.directory_error_not_allowed)
    is ExternalDirectoryException.InvalidCircuit ->
        UiText(Res.string.directory_error_circuit, listOf(VisitingSpeaker.MAX_NAME_LENGTH))
    is ExternalDirectoryException.InvalidCongregation ->
        UiText(Res.string.directory_error_congregation, listOf(VisitingSpeaker.MAX_NAME_LENGTH))
    is ExternalDirectoryException.InvalidSpeaker -> UiText(
        Res.string.directory_error_speaker,
        listOf(
            VisitingSpeaker.MAX_NAME_LENGTH,
            VisitingSpeaker.MAX_PHONE_LENGTH,
            VisitingSpeaker.MAX_EMAIL_LENGTH,
            VisitingSpeaker.STARS,
        ),
    )
    is ExternalDirectoryException.CircuitNotEmpty -> UiText(Res.string.directory_error_circuit_used)
    is ExternalDirectoryException.CongregationNotEmpty -> UiText(Res.string.directory_error_congregation_used)
}

private fun NotificationException.text(): UiText = when (this) {
    is NotificationException.NotAllowed -> UiText(Res.string.announce_not_allowed)
    is NotificationException.Invalid -> UiText(Res.string.announce_invalid)
}

private fun ReleaseRequirementException.text(): UiText = when (this) {
    is ReleaseRequirementException.InvalidVersion -> UiText(Res.string.release_error_version)
    is ReleaseRequirementException.NewerThanApp -> UiText(Res.string.release_error_too_new, listOf(appVersion))
    is ReleaseRequirementException.NotHttps -> UiText(Res.string.release_error_https)
    is ReleaseRequirementException.UrlTooLong -> UiText(Res.string.release_error_url_long)
    is ReleaseRequirementException.NotAllowed -> UiText(Res.string.release_error_not_allowed)
}
