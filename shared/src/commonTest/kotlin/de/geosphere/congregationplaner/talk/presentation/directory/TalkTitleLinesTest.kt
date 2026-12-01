package de.geosphere.congregationplaner.talk.presentation.directory

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkTitleChange
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals

class TalkTitleLinesTest {
    private val today = LocalDate(2026, 12, 1)
    private val talks = listOf(
        Talk(12, "Der Weg zum Glück"),
        Talk(45, "Alter Titel", titleChanges = listOf(TalkTitleChange(LocalDate(2026, 1, 1), "Neuer Titel"))),
    )

    @Test
    fun `each number gets its current title in input order`() {
        assertEquals(listOf("45 – Neuer Titel", "12 – Der Weg zum Glück"), talkTitleLines("45; 12", talks, today))
    }

    @Test
    fun `unknown numbers are marked and invalid entries and duplicates are skipped`() {
        assertEquals(
            listOf("999 – nicht in der Vortragsliste", "12 – Der Weg zum Glück"),
            talkTitleLines("999 abc 12 12", talks, today),
        )
    }

    @Test
    fun `empty input gives no lines`() {
        assertEquals(emptyList(), talkTitleLines("", talks, today))
    }
}
