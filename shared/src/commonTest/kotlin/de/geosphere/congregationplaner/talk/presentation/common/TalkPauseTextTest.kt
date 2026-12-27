package de.geosphere.congregationplaner.talk.presentation.common

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.talk_pause_between
import congregationplaner.shared.generated.resources.talk_pause_forever
import congregationplaner.shared.generated.resources.talk_pause_from
import congregationplaner.shared.generated.resources.talk_pause_until
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkPauseTextTest {
    private val march1 = LocalDate(2027, 3, 1)
    private val may31 = LocalDate(2027, 5, 31)

    @Test
    fun `the four forms of a pause have their own text`() {
        assertEquals(UiText(Res.string.talk_pause_forever), TalkPause().text())
        assertEquals(UiText(Res.string.talk_pause_from, listOf("01.03.2027")), TalkPause(from = march1).text())
        assertEquals(UiText(Res.string.talk_pause_until, listOf("31.05.2027")), TalkPause(to = may31).text())
        assertEquals(
            UiText(Res.string.talk_pause_between, listOf("01.03.2027", "31.05.2027")),
            TalkPause(march1, may31).text(),
        )
    }
}
