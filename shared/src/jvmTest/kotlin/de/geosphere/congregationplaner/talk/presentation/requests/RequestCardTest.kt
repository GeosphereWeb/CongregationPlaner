package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.contact_kind_email
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.presentation.common.ContactMenuEntry
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RequestCardTest {
    private val request = SpeakerRequest(
        "r1",
        LocalDate(2026, 11, 28),
        speakerMemberId = "m1",
        speakerLastName = "Jahr",
        speakerFirstName = "Martin",
        speakerCongregation = "Miesbach West",
    )
    private val entries =
        listOf(ContactMenuEntry(Res.string.contact_kind_email, "mailto:martin@example.org", ContactKind.EMAIL))

    private fun showOnPhoneWidth(open: OpenRequest) = runComposeUiTest {
        setContent {
            // A phone card: the actions no longer fit on one line and wrap.
            Box(Modifier.width(PHONE_CARD_WIDTH.dp)) {
                RequestCard(open, entries, "m1", canEdit = true, isSaving = false, SpeakerRequestsActions())
            }
        }
        onNodeWithText("Kontakt eintragen").assertIsDisplayed()
        onNodeWithText(if (open.slot == null) "Tag zuweisen" else "Zugesagt").assertIsDisplayed()
    }

    @Test
    fun aWrappedAssignButtonStaysVisible() = showOnPhoneWidth(OpenRequest(request, null, false, false))

    @Test
    fun aWrappedAcceptButtonStaysVisible() = showOnPhoneWidth(
        OpenRequest(request, TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0), requestId = "r1"), false, false),
    )

    @Test
    fun tappingADoneStepAsksToTakeItBack() = runComposeUiTest {
        val reached = request.copy(
            contactAttempts = listOf(ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.REACHED)),
        )
        val slot = TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0), requestId = "r1")
        val asked = mutableListOf<RequestStep>()
        setContent {
            Box(Modifier.width(PHONE_CARD_WIDTH.dp)) {
                RequestCard(
                    OpenRequest(reached, slot, false, false),
                    entries,
                    "m1",
                    canEdit = true,
                    isSaving = false,
                    SpeakerRequestsActions(onRevertStep = { _, step -> asked += step }),
                )
            }
        }

        onNodeWithText("Termin zugewiesen").performClick()
        onNodeWithText("Kontaktiert").performClick()

        assertEquals(listOf(RequestStep.DATE_ASSIGNED, RequestStep.CONTACTED), asked)
    }

    private companion object {
        const val PHONE_CARD_WIDTH = 340
    }
}
