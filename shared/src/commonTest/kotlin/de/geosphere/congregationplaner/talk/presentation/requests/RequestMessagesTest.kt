package de.geosphere.congregationplaner.talk.presentation.requests

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_error_slot_changed
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.request_error_save
import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import kotlin.test.Test
import kotlin.test.assertEquals

class RequestMessagesTest {
    @Test
    fun `the demo hint and schedule errors keep their reason while others get the fallback`() {
        assertEquals(
            UiText(Res.string.raw_text, listOf("Demomodus: Änderungen werden nicht gespeichert.")),
            messageOf(DemoModeException()),
        )
        assertEquals(
            UiText(Res.string.planning_error_slot_changed),
            messageOf(TalkScheduleException.SlotChanged()),
        )
        assertEquals(UiText(Res.string.request_error_save), messageOf(IllegalStateException("HTTP 500")))
    }
}
