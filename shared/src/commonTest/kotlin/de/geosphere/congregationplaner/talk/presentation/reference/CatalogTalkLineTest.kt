package de.geosphere.congregationplaner.talk.presentation.reference

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogTalkLineTest {
    private val today = LocalDate(2027, 2, 7)

    @Test
    fun `an active talk shows its title only`() {
        assertEquals(
            CatalogTalkLine("12 – Gottes Wort", unavailable = false, pauseText = null),
            catalogTalkLine(Talk(12, "Gottes Wort"), today),
        )
    }

    @Test
    fun `a paused talk shows its period but is not marked unavailable`() {
        val talk = Talk(12, "Gottes Wort").copy(pause = TalkPause(to = LocalDate(2027, 5, 31)))

        assertEquals(
            CatalogTalkLine("12 – Gottes Wort", unavailable = false, pauseText = "inaktiv bis 31.05.2027"),
            catalogTalkLine(talk, today),
        )
    }

    @Test
    fun `a talk without a version for today is unavailable`() {
        val talk = Talk(14, listOf(TalkVersion("Alt", validTo = LocalDate(2020, 1, 1)))).copy(pause = TalkPause())

        assertEquals(
            CatalogTalkLine("14 – Alt", unavailable = true, pauseText = "dauerhaft inaktiv"),
            catalogTalkLine(talk, today),
        )
    }
}
