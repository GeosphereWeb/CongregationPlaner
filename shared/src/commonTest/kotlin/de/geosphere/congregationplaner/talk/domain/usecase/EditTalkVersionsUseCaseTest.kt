package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditTalkVersionsUseCaseTest {
    private val edit = EditTalkVersionsUseCase()
    private val first = TalkVersion("Erster")

    @Test
    fun `add appends a version from the date with the last title`() {
        val date = LocalDate(2027, 3, 1)
        assertEquals(
            listOf(first, TalkVersion("Erster", validFrom = date)),
            edit(listOf(first), TalkVersionEdit.Add(date)),
        )
    }

    @Test
    fun `add does nothing at the maximum`() {
        val ten = List(10) { TalkVersion("T$it") }
        assertFalse(edit.canAdd(ten))
        assertEquals(ten, edit(ten, TalkVersionEdit.Add(LocalDate(2027, 1, 1))))
    }

    @Test
    fun `the last version cannot be removed`() {
        assertFalse(edit.canRemove(listOf(first)))
        assertEquals(listOf(first), edit(listOf(first), TalkVersionEdit.Remove(0)))
        assertTrue(edit.canRemove(listOf(first, first)))
        assertEquals(listOf(first), edit(listOf(first, TalkVersion("Zweiter")), TalkVersionEdit.Remove(1)))
    }

    @Test
    fun `change replaces the version at the index`() {
        val changed = TalkVersion("Neu", validTo = LocalDate(2027, 1, 1))
        assertEquals(listOf(changed), edit(listOf(first), TalkVersionEdit.Change(0, changed)))
    }
}
