package de.geosphere.congregationplaner.user.presentation.profile

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.raw_text
import congregationplaner.shared.generated.resources.saved
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.DEFAULT_MESSAGE_TEMPLATES
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.usecase.EditMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.MessageTemplateEdit
import de.geosphere.congregationplaner.user.domain.usecase.ObserveMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.domain.usecase.SaveMessageTemplatesUseCase
import de.geosphere.congregationplaner.user.testing.FakeMessageTemplateRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class MessageTemplatesViewModelTest {
    private val member = AppUser(uid = "u1", approved = true, congregation = testCongregation)
    private lateinit var repository: FakeMessageTemplateRepository
    private lateinit var viewModel: MessageTemplatesViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        repository = FakeMessageTemplateRepository()
        viewModel = MessageTemplatesViewModel(
            ObserveMessageTemplatesUseCase(repository),
            SaveMessageTemplatesUseCase(repository),
            EditMessageTemplatesUseCase(),
        )
        viewModel.onUserChanged(member)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private val state get() = viewModel.uiState.value

    @Test
    fun `the defaults are shown until own templates are saved`() {
        assertEquals(DEFAULT_MESSAGE_TEMPLATES, state.saved)
        assertTrue(state.canAdd && state.canRemove)
        assertNull(state.draft)
        assertFalse(state.canSaveDraft)
    }

    @Test
    fun `an unchanged template page cannot be saved`() {
        viewModel.openTemplate(1)

        assertEquals(DEFAULT_MESSAGE_TEMPLATES[1], state.draft?.template)
        assertFalse(state.canSaveDraft)
    }

    @Test
    fun `saving a template page writes the list and closes the page`() {
        viewModel.openTemplate(1)
        viewModel.editDraft(MessageTemplate("Erinnerung", "Neu", attachCalendar = false))
        assertTrue(state.canSaveDraft)

        viewModel.saveDraft()

        val stored = repository.saved.single().second
        assertEquals(MessageTemplate("Erinnerung", "Neu", attachCalendar = false), stored[1])
        assertEquals(DEFAULT_MESSAGE_TEMPLATES[0], stored[0])
        assertNull(state.draft)
        assertEquals(UiText(Res.string.saved), state.message)
    }

    @Test
    fun `a new template is added on save`() {
        viewModel.openNewTemplate()
        assertTrue(assertNotNull(state.draft).isNew)
        assertTrue(state.canSaveDraft)

        viewModel.saveDraft()

        assertEquals(MessageTemplate("Vorlage 4", "Hallo {Vorname},"), repository.saved.single().second.last())
        assertNull(state.draft)
    }

    @Test
    fun `an invalid draft cannot be saved`() {
        viewModel.openTemplate(0)
        viewModel.editDraft(MessageTemplate("A", ""))

        assertFalse(state.canSaveDraft)
        viewModel.saveDraft()
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `a failed save keeps the page open with the draft`() {
        repository.saveResult = Result.failure(IllegalStateException("offline"))
        viewModel.openTemplate(0)
        viewModel.editDraft(MessageTemplate("Neu", "Text"))

        viewModel.saveDraft()

        assertEquals(MessageTemplate("Neu", "Text"), state.draft?.template)
        assertEquals(UiText(Res.string.raw_text, listOf("offline")), state.message)
        assertTrue(state.isError)
        assertFalse(state.isSaving)
    }

    @Test
    fun `closing the page drops the draft`() {
        viewModel.openTemplate(0)
        viewModel.editDraft(MessageTemplate("Neu", "Text"))

        viewModel.closeDraft()

        assertNull(state.draft)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `remove saves right away`() {
        viewModel.openTemplate(2)

        viewModel.edit(MessageTemplateEdit.Remove(2))

        assertEquals(DEFAULT_MESSAGE_TEMPLATES.take(2), repository.saved.single().second)
        assertNull(state.draft)
    }

    @Test
    fun `make default saves right away`() {
        viewModel.edit(MessageTemplateEdit.MakeDefault(2))

        assertEquals(DEFAULT_MESSAGE_TEMPLATES[2], repository.saved.single().second.first())
    }

    @Test
    fun `move saves right away`() {
        viewModel.edit(MessageTemplateEdit.Move(0, 2))

        assertEquals(DEFAULT_MESSAGE_TEMPLATES[0], repository.saved.single().second.last())
    }

    @Test
    fun `the last template cannot be removed`() {
        repository.templates.value = listOf(MessageTemplate("Einzig", "Text"))

        viewModel.edit(MessageTemplateEdit.Remove(0))

        assertFalse(state.canRemove)
        assertTrue(repository.saved.isEmpty())
    }

    @Test
    fun `actions are ignored while saving`() {
        repository.suspendSaves = true
        viewModel.edit(MessageTemplateEdit.Move(0, 2))
        assertTrue(state.isSaving)

        viewModel.edit(MessageTemplateEdit.MakeDefault(1))
        viewModel.openTemplate(0)

        assertEquals(1, repository.saveCalls)
        assertNull(state.draft)
    }

    @Test
    fun `make default is offered only for an unchanged page`() {
        viewModel.openTemplate(2)
        assertTrue(assertNotNull(state.draft).canMakeDefault)

        viewModel.editDraft(MessageTemplate("Dank", "Neu"))

        assertFalse(assertNotNull(state.draft).canMakeDefault)
        viewModel.edit(MessageTemplateEdit.MakeDefault(2))
        assertTrue(repository.saved.isEmpty())
        assertEquals(MessageTemplate("Dank", "Neu"), state.draft?.template)
    }

    @Test
    fun `saving does not overwrite a template that moved on another device`() {
        viewModel.openTemplate(1)
        viewModel.editDraft(MessageTemplate("Erinnerung", "Neu", attachCalendar = true))
        repository.templates.value = listOf(DEFAULT_MESSAGE_TEMPLATES[0], DEFAULT_MESSAGE_TEMPLATES[2])

        viewModel.saveDraft()

        assertTrue(repository.saved.isEmpty())
        assertTrue(state.isError)
        assertEquals(MessageTemplate("Erinnerung", "Neu", attachCalendar = true), state.draft?.template)
    }

    @Test
    fun `a new template is not lost when the list filled up on another device`() {
        viewModel.openNewTemplate()
        repository.templates.value = (1..10).map { MessageTemplate("V$it", "Text") }

        viewModel.saveDraft()

        assertTrue(repository.saved.isEmpty())
        assertTrue(state.isError)
        assertTrue(assertNotNull(state.draft).isNew)
    }
}
