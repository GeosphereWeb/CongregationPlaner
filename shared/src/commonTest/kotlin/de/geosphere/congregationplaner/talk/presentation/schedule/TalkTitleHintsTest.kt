package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_talk_disabled
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.usecase.SlotTalkCheck
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class TalkTitleHintsTest {
    @Test
    fun `the slot hint names who made the talk unavailable`() {
        assertEquals(unavailableTalkHint(40), talkCheckHint(SlotTalkCheck(inactiveNumber = 40)))
        assertEquals(
            UiText(Res.string.planning_talk_disabled, listOf(12)),
            talkCheckHint(SlotTalkCheck(disabledNumber = 12)),
        )
        assertNull(talkCheckHint(SlotTalkCheck()))
    }
}
