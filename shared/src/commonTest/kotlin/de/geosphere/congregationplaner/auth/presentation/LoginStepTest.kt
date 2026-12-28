package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_global_admin_title
import congregationplaner.shared.generated.resources.login_new_congregation
import congregationplaner.shared.generated.resources.login_step
import congregationplaner.shared.generated.resources.login_which_congregation
import congregationplaner.shared.generated.resources.select_circuit_value
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.organization.domain.model.SelectedCongregation
import de.geosphere.congregationplaner.organization.presentation.selection.CongregationSelectionUiState
import de.geosphere.congregationplaner.organization.presentation.selection.NewCongregationDraft
import de.geosphere.congregationplaner.organization.presentation.selection.OrgLevelSelection
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LoginStepTest {
    private val ref = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val selected = SelectedCongregation(ref, "Berlin", "Mitte")

    @Test
    fun `without a congregation the first step asks for it`() {
        assertEquals(
            LoginStep(
                stepLabel = UiText(Res.string.login_step, listOf(1, 2)),
                title = UiText(Res.string.login_which_congregation),
            ),
            loginStep(CongregationSelectionUiState(), globalLogin = false),
        )
    }

    @Test
    fun `a chosen congregation leads to the credentials`() {
        assertEquals(
            LoginStep(
                stepLabel = UiText(Res.string.login_step, listOf(2, 2)),
                title = rawText("Berlin"),
                previousSteps = listOf(UiText(Res.string.select_circuit_value, listOf("Mitte"))),
                showCredentials = true,
                canSignIn = true,
            ),
            loginStep(CongregationSelectionUiState(selected = selected), globalLogin = false),
        )
    }

    @Test
    fun `picking again hides the credentials`() {
        val picking = CongregationSelectionUiState(
            selected = selected,
            levels = listOf(OrgLevelSelection(OrgLevel.REGION)),
        )

        val step = loginStep(picking, globalLogin = false)

        assertFalse(step.showCredentials)
        assertEquals(UiText(Res.string.login_which_congregation), step.title)
        assertEquals(emptyList(), step.previousSteps)
    }

    @Test
    fun `a global admin skips the congregation`() {
        assertEquals(
            LoginStep(
                stepLabel = UiText(Res.string.login_step, listOf(2, 2)),
                title = UiText(Res.string.login_global_admin_title),
                showCredentials = true,
                canSignIn = true,
            ),
            loginStep(CongregationSelectionUiState(selected = selected), globalLogin = true),
        )
    }

    @Test
    fun `a new congregation adds the name step`() {
        val draft = NewCongregationDraft(circuitIds = ref.ids.dropLast(1), circuitName = "609a", name = "Nord")

        val step = loginStep(CongregationSelectionUiState(newCongregation = draft), globalLogin = false)

        assertEquals(UiText(Res.string.login_step, listOf(2, 3)), step.stepLabel)
        assertEquals(UiText(Res.string.login_new_congregation), step.title)
        assertEquals(listOf(UiText(Res.string.select_circuit_value, listOf("609a"))), step.previousSteps)
        assertTrue(step.isNewCongregationFlow)
        assertTrue(step.canSignIn)

        val confirmed = loginStep(
            CongregationSelectionUiState(newCongregation = draft.copy(confirmed = true)),
            globalLogin = false,
        )
        assertEquals(UiText(Res.string.login_step, listOf(3, 3)), confirmed.stepLabel)
        assertEquals(rawText("Nord"), confirmed.title)
    }
}
