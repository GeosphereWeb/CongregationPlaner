package de.geosphere.congregationplaner.talk.presentation.congregationtalks

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.talk_pause_country
import congregationplaner.shared.generated.resources.talk_pause_from
import congregationplaner.shared.generated.resources.talk_pause_until
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class CongregationTalkRowTest {
    private val today = LocalDate(2027, 2, 7)
    private val may31 = LocalDate(2027, 5, 31)
    private val talks = listOf(
        Talk(14, listOf(TalkVersion("Zurückgezogen", validTo = LocalDate(2026, 12, 31)))),
        Talk(13, "Pausiert").copy(congregationPause = TalkPause(to = may31)),
        Talk(12, listOf(TalkVersion("Alt", validTo = LocalDate(2026, 12, 31)), TalkVersion("Neu"))),
    )

    @Test
    fun `rows show today's title and the pause state`() {
        val rows = congregationTalkRows(talks, today, query = "")

        assertEquals(listOf(12, 13, 14), rows.map { it.number })
        assertEquals(listOf("Neu", "Pausiert", "Zurückgezogen"), rows.map { it.title })
        assertEquals(listOf(true, true, false), rows.map { it.availableInCountry })
        assertEquals(listOf(null, TalkPause(to = may31), null), rows.map { it.pause })
    }

    @Test
    fun `heading joins the number and today's title`() {
        val row = congregationTalkRows(listOf(Talk(12, "Gottes Wort ist lebendig")), today, "").single()

        assertEquals("12 – Gottes Wort ist lebendig", row.heading)
    }

    @Test
    fun `a paused talk shows its period`() {
        val row = congregationTalkRows(talks, today, "13").single()

        assertEquals(UiText(Res.string.talk_pause_until, listOf("31.05.2027")), row.supporting)
        assertNull(congregationTalkRows(talks, today, "12").single().supporting)
    }

    @Test
    fun `a future country pause is named and keeps the switch`() {
        val future = Talk(12, "A").copy(pause = TalkPause(from = LocalDate(2027, 6, 1)))

        val row = congregationTalkRows(listOf(future), today, "").single()

        assertEquals(true, row.availableInCountry)
        assertEquals(
            UiText(Res.string.talk_pause_country, listOf(UiText(Res.string.talk_pause_from, listOf("01.06.2027")))),
            row.supporting,
        )
    }

    @Test
    fun `a talk paused by the country today has no switch`() {
        val paused = Talk(12, "A").copy(pause = TalkPause(to = may31), congregationPause = TalkPause())

        val row = congregationTalkRows(listOf(paused), today, "").single()

        assertEquals(false, row.availableInCountry)
        assertEquals(
            UiText(Res.string.talk_pause_country, listOf(UiText(Res.string.talk_pause_until, listOf("31.05.2027")))),
            row.supporting,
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
        // The settings may still hold a number the catalog no longer has: the catalog alone makes the rows.
        assertEquals(listOf(12, 13, 14), congregationTalkRows(talks, today, "").map { it.number })
    }
}
