package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class CongregationTalkRowTest {
    private val today = LocalDate(2027, 2, 7)
    private val talks = listOf(
        Talk(14, listOf(TalkVersion("Zurückgezogen", validTo = LocalDate(2026, 12, 31)))),
        Talk(13, "Abgeschaltet").copy(congregationPause = TalkPause()),
        Talk(12, listOf(TalkVersion("Alt", validTo = LocalDate(2026, 12, 31)), TalkVersion("Neu"))),
    )

    @Test
    fun `rows show today's title and the switch state`() {
        assertEquals(
            listOf(
                CongregationTalkRow(12, "Neu", availableInCountry = true, disabled = false),
                CongregationTalkRow(13, "Abgeschaltet", availableInCountry = true, disabled = true),
                CongregationTalkRow(14, "Zurückgezogen", availableInCountry = false, disabled = false),
            ),
            congregationTalkRows(talks, today, query = ""),
        )
    }

    @Test
    fun `the query filters by number and title`() {
        assertEquals(listOf(13), congregationTalkRows(talks, today, " 13").map { it.number })
        assertEquals(listOf(12), congregationTalkRows(talks, today, "neu").map { it.number })
        assertEquals(listOf(14), congregationTalkRows(talks, today, "zurück").map { it.number })
    }

    @Test
    fun `numbers only in the settings make no row`() {
        // 99 is switched off in the settings but no longer in the catalog: the catalog alone makes the rows.
        assertEquals(listOf(12, 13, 14), congregationTalkRows(talks, today, "").map { it.number })
    }
}
