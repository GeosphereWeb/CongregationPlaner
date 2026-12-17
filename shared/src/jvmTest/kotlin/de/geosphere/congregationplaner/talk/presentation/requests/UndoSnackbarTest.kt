package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class UndoSnackbarTest {
    private val today = LocalDate(2026, 12, 17)
    private val accepted = OpenRequest(
        SpeakerRequest("r1", LocalDate(2026, 11, 29), speakerMemberId = "m1", speakerLastName = "Huber"),
        TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0), speakerMemberId = "m1", speakerLastName = "Huber"),
        needsFollowUp = false,
        datePassed = false,
    )

    @Test
    fun undoMessageGoesAwayOnItsOwn() = runComposeUiTest {
        var dismissed = false
        setContent {
            SpeakerRequestsContent(
                SpeakerRequestsUiState(today, canEdit = true, isLoading = false, undo = RequestUndo.Accepted(accepted)),
                SpeakerRequestsActions(onDismissUndo = { dismissed = true }),
            )
        }
        onNodeWithText("Rückgängig").assertExists()

        mainClock.advanceTimeBy(UNDO_SHOWN_AT_MOST_MS)
        waitForIdle()

        assertTrue(dismissed)
        onNodeWithText("Rückgängig").assertDoesNotExist()
    }

    private companion object {
        // Longer than SnackbarDuration.Long (10 s): an indefinite snackbar would still be shown.
        const val UNDO_SHOWN_AT_MOST_MS = 15_000L
    }
}
