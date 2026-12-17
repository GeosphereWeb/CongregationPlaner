package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.talk.domain.model.TalkScheduleException
import kotlin.test.Test
import kotlin.test.assertEquals

class RequestMessagesTest {
    @Test
    fun `the demo hint and schedule errors keep their text while others get the fallback`() {
        assertEquals("Demomodus: Änderungen werden nicht gespeichert.", messageOf(DemoModeException()))
        assertEquals(TalkScheduleException.SlotChanged().message, messageOf(TalkScheduleException.SlotChanged()))
        assertEquals("Die Anfrage konnte nicht gespeichert werden.", messageOf(IllegalStateException("HTTP 500")))
    }
}
