package de.geosphere.congregationplaner.talk.presentation.common

import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkPauseTextTest {
    private val march1 = LocalDate(2027, 3, 1)
    private val may31 = LocalDate(2027, 5, 31)

    @Test
    fun `the four forms of a pause have their own text`() {
        assertEquals("dauerhaft inaktiv", TalkPause().text())
        assertEquals("inaktiv ab 01.03.2027", TalkPause(from = march1).text())
        assertEquals("inaktiv bis 31.05.2027", TalkPause(to = may31).text())
        assertEquals("inaktiv 01.03.2027 – 31.05.2027", TalkPause(march1, may31).text())
    }
}
