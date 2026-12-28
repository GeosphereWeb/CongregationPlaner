package de.geosphere.congregationplaner.presentation.text

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.announce_invalid
import congregationplaner.shared.generated.resources.auth_error_name
import congregationplaner.shared.generated.resources.demo_mode_refused
import congregationplaner.shared.generated.resources.event_error_dates
import congregationplaner.shared.generated.resources.event_no_permission
import congregationplaner.shared.generated.resources.group_error_duplicate
import congregationplaner.shared.generated.resources.member_error_family
import congregationplaner.shared.generated.resources.org_error_name_missing
import congregationplaner.shared.generated.resources.problem_needs_app
import congregationplaner.shared.generated.resources.problem_not_xlsx
import congregationplaner.shared.generated.resources.release_error_too_new
import congregationplaner.shared.generated.resources.save_failed
import de.geosphere.congregationplaner.auth.domain.model.AuthException
import de.geosphere.congregationplaner.event.domain.model.SpecialEventException
import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.notification.domain.model.NotificationException
import de.geosphere.congregationplaner.organization.domain.model.OrgUnitException
import de.geosphere.congregationplaner.organization.domain.usecase.MissingPermissionException
import de.geosphere.congregationplaner.problem.LocalProblem
import de.geosphere.congregationplaner.problem.LocalProblemException
import de.geosphere.congregationplaner.release.domain.model.ReleaseRequirementException
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ErrorTextsTest {
    @Test
    fun `known failures are translated`() {
        assertEquals(UiText(Res.string.demo_mode_refused), DemoModeException().knownText())
        assertEquals(UiText(Res.string.event_no_permission), MissingPermissionException().knownText())
        assertEquals(UiText(Res.string.problem_needs_app), LocalProblemException(LocalProblem.NEEDS_APP).knownText())
        assertEquals(
            UiText(Res.string.problem_not_xlsx, listOf("x")),
            LocalProblemException(LocalProblem.NOT_XLSX, "x").knownText(),
        )
        assertEquals(UiText(Res.string.auth_error_name), AuthException.MissingName().knownText())
        assertEquals(UiText(Res.string.event_error_dates), SpecialEventException.InvalidDates().knownText())
        assertEquals(UiText(Res.string.org_error_name_missing), OrgUnitException.MissingName().knownText())
        assertEquals(UiText(Res.string.group_error_duplicate), ServiceGroupException.DuplicateName().knownText())
        assertEquals(UiText(Res.string.member_error_family), MemberProfileException.InvalidFamily().knownText())
        assertEquals(UiText(Res.string.announce_invalid), NotificationException.Invalid().knownText())
        assertEquals(
            UiText(Res.string.release_error_too_new, listOf("1.0.0")),
            ReleaseRequirementException.NewerThanApp("1.0.0").knownText(),
        )
    }

    @Test
    fun `unknown failures keep their message`() {
        assertNull(IllegalStateException("offline").knownText())
        assertEquals(rawText("offline"), IllegalStateException("offline").messageOr(Res.string.save_failed))
        assertEquals(UiText(Res.string.save_failed), IllegalStateException().messageOr(Res.string.save_failed))
    }
}
