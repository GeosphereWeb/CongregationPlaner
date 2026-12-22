package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class EditMessageTemplatesUseCaseTest {
    private val edit = EditMessageTemplatesUseCase()
    private val three = DEFAULT_MESSAGE_TEMPLATES

    @Test
    fun `add appends the given template until ten`() {
        val ten = (4..10).fold(three) { list, _ -> edit(list, MessageTemplateEdit.Add(edit.newTemplate(list))) }

        assertEquals(10, ten.size)
        assertEquals(MessageTemplate("Vorlage 10", "Hallo {Vorname}, "), ten.last())
        assertFalse(edit.canAdd(ten))
        assertEquals(ten, edit(ten, MessageTemplateEdit.Add(MessageTemplate("Elf", "Text"))))
    }

    @Test
    fun `a new template is numbered and attaches no calendar`() {
        assertEquals(MessageTemplate("Vorlage 4", "Hallo {Vorname}, ", attachCalendar = false), edit.newTemplate(three))
    }

    @Test
    fun `changes keep the calendar switch`() {
        val changed = edit(three, MessageTemplateEdit.Change(0, MessageTemplate("A", "B", attachCalendar = true)))

        assertTrue(changed.first().attachCalendar)
        assertTrue(edit.isValid(changed))
    }

    @Test
    fun `only the reminder attaches the calendar by default`() {
        assertEquals(listOf(false, true, false), DEFAULT_MESSAGE_TEMPLATES.map { it.attachCalendar })
    }

    @Test
    fun `remove keeps at least one template`() {
        val one = edit(edit(three, MessageTemplateEdit.Remove(0)), MessageTemplateEdit.Remove(0))

        assertEquals(listOf(three[2]), one)
        assertFalse(edit.canRemove(one))
        assertEquals(one, edit(one, MessageTemplateEdit.Remove(0)))
    }

    @Test
    fun `make default moves the template to the top`() {
        assertEquals(listOf(three[2], three[0], three[1]), edit(three, MessageTemplateEdit.MakeDefault(2)))
        assertEquals(three, edit(three, MessageTemplateEdit.MakeDefault(9)))
    }

    @Test
    fun `move down puts the template after its neighbours`() {
        assertEquals(listOf(three[1], three[2], three[0]), edit(three, MessageTemplateEdit.Move(0, 2)))
    }

    @Test
    fun `move to the top makes the template the default`() {
        assertEquals(listOf(three[2], three[0], three[1]), edit(three, MessageTemplateEdit.Move(2, 0)))
    }

    @Test
    fun `move with an invalid index changes nothing`() {
        assertEquals(three, edit(three, MessageTemplateEdit.Move(-1, 1)))
        assertEquals(three, edit(three, MessageTemplateEdit.Move(0, 3)))
    }

    @Test
    fun `changes are cut to the limits and validity follows the save rules`() {
        val changed = edit(three, MessageTemplateEdit.Change(0, MessageTemplate("x".repeat(60), "")))

        assertEquals(MessageTemplate.MAX_NAME_LENGTH, changed.first().name.length)
        assertFalse(edit.isValid(changed))
        assertTrue(edit.isValid(three))
    }
}
