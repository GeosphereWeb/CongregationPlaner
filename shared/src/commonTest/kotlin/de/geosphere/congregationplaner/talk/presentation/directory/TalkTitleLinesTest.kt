package de.geosphere.congregationplaner.talk.presentation.directory

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.directory_talk_unknown
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkTitleLinesTest {
    private val today = LocalDate(2026, 12, 1)
    private val talks = listOf(
        Talk(12, "Der Weg zum Glück"),
        Talk(
            45,
            listOf(
                TalkVersion("Alter Titel", validTo = LocalDate(2025, 12, 31)),
                TalkVersion("Neuer Titel", validFrom = LocalDate(2026, 1, 1)),
            ),
        ),
    )

    private fun line(text: String) = UiText(Res.string.raw_text, listOf(text))

    @Test
    fun `each number gets its current title in input order`() {
        assertEquals(
            listOf(line("45 – Neuer Titel"), line("12 – Der Weg zum Glück")),
            talkTitleLines("45; 12", talks, today),
        )
    }

    @Test
    fun `unknown numbers are marked and invalid entries and duplicates are skipped`() {
        assertEquals(
            listOf(UiText(Res.string.directory_talk_unknown, listOf(999)), line("12 – Der Weg zum Glück")),
            talkTitleLines("999 abc 12 12", talks, today),
        )
    }

    @Test
    fun `empty input gives no lines`() {
        assertEquals(emptyList(), talkTitleLines("", talks, today))
    }

    @Test
    fun `sorting orders numbers ascending and keeps non-numbers at the end`() {
        assertEquals("3, 12, 45, abc", sortedTalkText("45; 12 abc,3 12"))
        assertEquals("", sortedTalkText(""))
    }

    @Test
    fun `selection replaces listed numbers and keeps unlisted ones sorted`() {
        val withInactive = talks + Talk(7, listOf(TalkVersion("Pausiert", validTo = LocalDate(2000, 1, 1))))
        assertEquals(
            "7, 45, 999",
            withTalkSelection("999, 12, 7, abc", setOf(45), withInactive, LocalDate(2026, 12, 6)),
        )
    }

    @Test
    fun `toggling adds a missing number and removes a present one`() {
        assertEquals(setOf(1, 2), setOf(1).toggled(2))
        assertEquals(setOf(1), setOf(1, 2).toggled(2))
    }
}
