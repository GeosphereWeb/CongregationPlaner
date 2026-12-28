package de.geosphere.congregationplaner.presentation.text

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.announce_invalid
import congregationplaner.shared.generated.resources.announce_not_allowed
import congregationplaner.shared.generated.resources.auth_error_account_exists
import congregationplaner.shared.generated.resources.auth_error_current_password
import congregationplaner.shared.generated.resources.auth_error_email_in_use
import congregationplaner.shared.generated.resources.auth_error_email_mismatch
import congregationplaner.shared.generated.resources.auth_error_google
import congregationplaner.shared.generated.resources.auth_error_google_in_use
import congregationplaner.shared.generated.resources.auth_error_link
import congregationplaner.shared.generated.resources.auth_error_name
import congregationplaner.shared.generated.resources.auth_error_password_mismatch
import congregationplaner.shared.generated.resources.auth_error_recent_login
import congregationplaner.shared.generated.resources.auth_error_registration
import congregationplaner.shared.generated.resources.auth_error_sign_in
import congregationplaner.shared.generated.resources.auth_error_weak_password
import congregationplaner.shared.generated.resources.cong_error_email
import congregationplaner.shared.generated.resources.cong_error_horizon
import congregationplaner.shared.generated.resources.cong_error_name_invalid
import congregationplaner.shared.generated.resources.cong_error_name_missing
import congregationplaner.shared.generated.resources.cong_error_name_taken
import congregationplaner.shared.generated.resources.cong_error_name_too_long
import congregationplaner.shared.generated.resources.directory_error_circuit
import congregationplaner.shared.generated.resources.directory_error_circuit_used
import congregationplaner.shared.generated.resources.directory_error_congregation
import congregationplaner.shared.generated.resources.directory_error_congregation_used
import congregationplaner.shared.generated.resources.directory_error_not_allowed
import congregationplaner.shared.generated.resources.directory_error_speaker
import congregationplaner.shared.generated.resources.event_error_audience
import congregationplaner.shared.generated.resources.event_error_dates
import congregationplaner.shared.generated.resources.event_error_icon
import congregationplaner.shared.generated.resources.event_error_title
import congregationplaner.shared.generated.resources.event_error_type_name
import congregationplaner.shared.generated.resources.event_no_permission
import congregationplaner.shared.generated.resources.group_error_duplicate
import congregationplaner.shared.generated.resources.group_error_leader
import congregationplaner.shared.generated.resources.group_error_name
import congregationplaner.shared.generated.resources.group_error_role
import congregationplaner.shared.generated.resources.member_error_address
import congregationplaner.shared.generated.resources.member_error_appointment
import congregationplaner.shared.generated.resources.member_error_contact_incomplete
import congregationplaner.shared.generated.resources.member_error_contact_invalid
import congregationplaner.shared.generated.resources.member_error_email
import congregationplaner.shared.generated.resources.member_error_family
import congregationplaner.shared.generated.resources.member_error_missing_name
import congregationplaner.shared.generated.resources.member_error_name_long
import congregationplaner.shared.generated.resources.member_error_no_account
import congregationplaner.shared.generated.resources.member_error_phone
import congregationplaner.shared.generated.resources.member_error_speaker
import congregationplaner.shared.generated.resources.member_error_talks
import congregationplaner.shared.generated.resources.member_error_too_many_contacts
import congregationplaner.shared.generated.resources.member_error_too_many_emails
import congregationplaner.shared.generated.resources.member_error_too_many_phones
import congregationplaner.shared.generated.resources.member_no_permission
import congregationplaner.shared.generated.resources.org_error_has_children
import congregationplaner.shared.generated.resources.org_error_name_missing
import congregationplaner.shared.generated.resources.org_error_name_too_long
import congregationplaner.shared.generated.resources.release_error_https
import congregationplaner.shared.generated.resources.release_error_not_allowed
import congregationplaner.shared.generated.resources.release_error_too_new
import congregationplaner.shared.generated.resources.release_error_url_long
import congregationplaner.shared.generated.resources.release_error_version
import congregationplaner.shared.generated.resources.template_error_invalid
import congregationplaner.shared.generated.resources.template_error_not_allowed
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationException
import de.geosphere.congregationplaner.congregation.domain.model.CongregationName
import de.geosphere.congregationplaner.congregation.domain.model.EventHorizon
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.EventTypeException
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.event.domain.model.SpecialEventException
import de.geosphere.congregationplaner.notification.domain.model.NotificationException
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.domain.model.OrgUnitException
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirementException
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectoryException
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.model.MessageTemplateException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import kotlin.test.Test
import kotlin.test.assertEquals

class ErrorTextsExhaustiveTest {
    private fun assertTexts(vararg cases: Pair<Throwable, UiText>) {
        cases.forEach { (failure, expected) -> assertEquals(expected, failure.knownText(), failure.toString()) }
    }

    @Test
    fun `every AuthException is translated`() = assertTexts(
        AuthException.AccountExistsForEmail() to UiText(Res.string.auth_error_account_exists),
        AuthException.EmailInUse() to UiText(Res.string.auth_error_email_in_use),
        AuthException.EmailMismatch() to UiText(Res.string.auth_error_email_mismatch),
        AuthException.GoogleAccountInUse() to UiText(Res.string.auth_error_google_in_use),
        AuthException.GoogleSignInFailed() to UiText(Res.string.auth_error_google),
        AuthException.LinkFailed() to UiText(Res.string.auth_error_link),
        AuthException.MissingName() to UiText(Res.string.auth_error_name),
        AuthException.PasswordMismatch() to UiText(Res.string.auth_error_password_mismatch),
        AuthException.RecentLoginRequired() to UiText(Res.string.auth_error_recent_login),
        AuthException.RegistrationFailed() to UiText(Res.string.auth_error_registration),
        AuthException.SignInFailed() to UiText(Res.string.auth_error_sign_in),
        AuthException.WeakPassword() to UiText(Res.string.auth_error_weak_password),
        AuthException.WrongCurrentPassword() to UiText(Res.string.auth_error_current_password),
    )

    @Test
    fun `every CongregationException is translated`() = assertTexts(
        CongregationException.EmailNotVerified() to UiText(Res.string.cong_error_email),
        CongregationException.InvalidEventHorizon() to
            UiText(Res.string.cong_error_horizon, listOf(EventHorizon.Unit.DAYS.max, EventHorizon.Unit.MONTHS.max)),
        CongregationException.InvalidName() to UiText(Res.string.cong_error_name_invalid),
        CongregationException.MissingName() to UiText(Res.string.cong_error_name_missing),
        CongregationException.NameTaken() to UiText(Res.string.cong_error_name_taken),
        CongregationException.NameTooLong() to
            UiText(Res.string.cong_error_name_too_long, listOf(CongregationName.MAX_LENGTH)),
        CongregationException.NotAllowed() to UiText(Res.string.event_no_permission),
    )

    @Test
    fun `every EventTypeException is translated`() = assertTexts(
        EventTypeException.InvalidIcon() to UiText(Res.string.event_error_icon),
        EventTypeException.InvalidName() to UiText(Res.string.event_error_type_name, listOf(EventType.MAX_NAME_LENGTH)),
        EventTypeException.NotAllowed() to UiText(Res.string.event_no_permission),
    )

    @Test
    fun `every ExternalDirectoryException is translated`() = assertTexts(
        ExternalDirectoryException.CircuitNotEmpty() to UiText(Res.string.directory_error_circuit_used),
        ExternalDirectoryException.CongregationNotEmpty() to UiText(Res.string.directory_error_congregation_used),
        ExternalDirectoryException.InvalidCircuit() to
            UiText(Res.string.directory_error_circuit, listOf(VisitingSpeaker.MAX_NAME_LENGTH)),
        ExternalDirectoryException.InvalidCongregation() to
            UiText(Res.string.directory_error_congregation, listOf(VisitingSpeaker.MAX_NAME_LENGTH)),
        ExternalDirectoryException.InvalidSpeaker() to
            UiText(
                Res.string.directory_error_speaker,
                listOf(
                    VisitingSpeaker.MAX_NAME_LENGTH,
                    VisitingSpeaker.MAX_PHONE_LENGTH,
                    VisitingSpeaker.MAX_EMAIL_LENGTH,
                    VisitingSpeaker.STARS,
                ),
            ),
        ExternalDirectoryException.NotAllowed() to UiText(Res.string.directory_error_not_allowed),
    )

    @Test
    fun `every MemberProfileException is translated`() = assertTexts(
        MemberProfileException.AccessWithoutAccount() to UiText(Res.string.member_error_no_account),
        MemberProfileException.AddressTooLong() to
            UiText(
                Res.string.member_error_address,
                listOf(MemberProfile.MAX_STREET_LENGTH, MemberProfile.MAX_POSTAL_CODE_LENGTH),
            ),
        MemberProfileException.AppointmentNotAllowed() to UiText(Res.string.member_error_appointment),
        MemberProfileException.IncompleteContact() to UiText(Res.string.member_error_contact_incomplete),
        MemberProfileException.InvalidContact() to
            UiText(
                Res.string.member_error_contact_invalid,
                listOf(
                    MemberProfile.MAX_CONTACT_NAME_LENGTH,
                    MemberProfile.MAX_RELATION_LENGTH,
                    MemberProfile.MAX_PHONE_LENGTH,
                ),
            ),
        MemberProfileException.InvalidEmail() to UiText(Res.string.member_error_email),
        MemberProfileException.InvalidFamily() to UiText(Res.string.member_error_family),
        MemberProfileException.InvalidPhone() to
            UiText(Res.string.member_error_phone, listOf(MemberProfile.MAX_PHONE_LENGTH)),
        MemberProfileException.InvalidTalks() to
            UiText(Res.string.member_error_talks, listOf(MemberProfile.MAX_TALKS, MemberProfile.MAX_TALK_NUMBER)),
        MemberProfileException.MissingName() to UiText(Res.string.member_error_missing_name),
        MemberProfileException.NameTooLong() to
            UiText(Res.string.member_error_name_long, listOf(MemberProfile.MAX_NAME_LENGTH)),
        MemberProfileException.NotAllowed() to UiText(Res.string.member_no_permission),
        MemberProfileException.SpeakerNotAllowed() to UiText(Res.string.member_error_speaker),
        MemberProfileException.TooManyContacts() to
            UiText(Res.string.member_error_too_many_contacts, listOf(MemberProfile.MAX_EMERGENCY_CONTACTS)),
        MemberProfileException.TooManyEmails() to
            UiText(Res.string.member_error_too_many_emails, listOf(MemberProfile.MAX_EMAILS)),
        MemberProfileException.TooManyPhones() to
            UiText(Res.string.member_error_too_many_phones, listOf(MemberProfile.MAX_PHONES_PER_CONTACT)),
    )

    @Test
    fun `every MessageTemplateException is translated`() = assertTexts(
        MessageTemplateException.Invalid() to
            UiText(
                Res.string.template_error_invalid,
                listOf(MessageTemplate.MAX_TEMPLATES, MessageTemplate.MAX_NAME_LENGTH, MessageTemplate.MAX_TEXT_LENGTH),
            ),
        MessageTemplateException.NotAllowed() to UiText(Res.string.template_error_not_allowed),
    )

    @Test
    fun `every NotificationException is translated`() = assertTexts(
        NotificationException.Invalid() to UiText(Res.string.announce_invalid),
        NotificationException.NotAllowed() to UiText(Res.string.announce_not_allowed),
    )

    @Test
    fun `every OrgUnitException is translated`() = assertTexts(
        OrgUnitException.HasChildren("Nord") to UiText(Res.string.org_error_has_children, listOf("Nord")),
        OrgUnitException.MissingName() to UiText(Res.string.org_error_name_missing),
        OrgUnitException.NameTooLong() to UiText(Res.string.org_error_name_too_long, listOf(OrgUnit.MAX_NAME_LENGTH)),
    )

    @Test
    fun `every ReleaseRequirementException is translated`() = assertTexts(
        ReleaseRequirementException.InvalidVersion() to UiText(Res.string.release_error_version),
        ReleaseRequirementException.NewerThanApp("1.0.0") to UiText(Res.string.release_error_too_new, listOf("1.0.0")),
        ReleaseRequirementException.NotAllowed() to UiText(Res.string.release_error_not_allowed),
        ReleaseRequirementException.NotHttps() to UiText(Res.string.release_error_https),
        ReleaseRequirementException.UrlTooLong() to UiText(Res.string.release_error_url_long),
    )

    @Test
    fun `every ServiceGroupException is translated`() = assertTexts(
        ServiceGroupException.DuplicateName() to UiText(Res.string.group_error_duplicate),
        ServiceGroupException.InvalidName() to UiText(
            Res.string.group_error_name,
            listOf(ServiceGroup.MAX_NAME_LENGTH),
        ),
        ServiceGroupException.LeaderExists("Max") to UiText(Res.string.group_error_leader, listOf("Max")),
        ServiceGroupException.NotAllowed() to UiText(Res.string.member_no_permission),
        ServiceGroupException.RoleNotAllowed() to UiText(Res.string.group_error_role),
    )

    @Test
    fun `every SpecialEventException is translated`() = assertTexts(
        SpecialEventException.InvalidDates() to UiText(Res.string.event_error_dates),
        SpecialEventException.InvalidTitle() to
            UiText(Res.string.event_error_title, listOf(SpecialEvent.MAX_TITLE_LENGTH)),
        SpecialEventException.MissingAudience() to UiText(Res.string.event_error_audience),
        SpecialEventException.NotAllowed() to UiText(Res.string.event_no_permission),
    )
}
