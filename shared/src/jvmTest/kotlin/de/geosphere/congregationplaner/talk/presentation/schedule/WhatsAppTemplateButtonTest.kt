package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import de.geosphere.congregationplaner.talk.data.SendOutcome
import de.geosphere.congregationplaner.talk.data.WhatsAppAttachmentSender
import de.geosphere.congregationplaner.talk.domain.model.CalendarFile
import de.geosphere.congregationplaner.talk.domain.model.WhatsAppMessage
import de.geosphere.congregationplaner.ui.list.SelectableListCard
import kotlinx.coroutines.runBlocking
import org.jetbrains.compose.resources.getString
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class WhatsAppTemplateButtonTest {
    private val invitation = WhatsAppMessage(
        "Einladung",
        "https://wa.me/49170?text=Einladung",
        calendar = CalendarFile("Vortrag-2027-12-05.ics", "BEGIN:VCALENDAR"),
    )
    private val reminder = WhatsAppMessage("Erinnerung", "https://wa.me/49170?text=Erinnerung")
    private val opened = mutableListOf<String>()
    private var selections = 0

    /** Leaves the calendar file on the clipboard, like the desktop does. */
    private val clipboardSender = object : WhatsAppAttachmentSender {
        override fun send(message: WhatsAppMessage) = SendOutcome.OPEN_LINK_WITH_PASTE_HINT
    }

    private fun ComposeUiTest.showListItem(vararg messages: WhatsAppMessage) = setContent {
        val uriHandler = object : UriHandler {
            override fun openUri(uri: String) {
                opened += uri
            }
        }
        CompositionLocalProvider(LocalUriHandler provides uriHandler) {
            Box(Modifier.width(LIST_WIDTH.dp)) {
                SelectableListCard(
                    selected = false,
                    onSelect = { selections++ },
                    onDelete = {},
                    actionsEnabled = true,
                    canDelete = false,
                    topAction = { WhatsAppTemplateButton(messages.toList(), clipboardSender) },
                ) { Text(TALK, Modifier.fillMaxWidth()) }
            }
        }
    }

    @Test
    fun thePasteHintLeavesTheListItemUnchangedAndClosesOnClick() = runComposeUiTest {
        showListItem(invitation)
        val before = onNodeWithText(TALK).getUnclippedBoundsInRoot()

        onNodeWithContentDescription("WhatsApp").performClick()

        onNodeWithText(pasteHint).assertIsDisplayed()
        assertEquals(before, onNodeWithText(TALK).getUnclippedBoundsInRoot())
        assertEquals(listOf(invitation.uri), opened)

        onNodeWithText(TALK).performClick()

        onNodeWithText(pasteHint).assertDoesNotExist()
        assertEquals(1, selections)
    }

    @Test
    fun severalTemplatesAreOfferedInAMenu() = runComposeUiTest {
        showListItem(invitation, reminder)

        onNodeWithContentDescription("WhatsApp").performClick()
        onNodeWithText("Erinnerung").performClick()

        onNodeWithText("Einladung").assertDoesNotExist()
        onNodeWithText(pasteHint).assertDoesNotExist()
        assertEquals(listOf(reminder.uri), opened)
    }

    private val pasteHint = runBlocking { getString(PASTE_CALENDAR_HINT) }

    private companion object {
        const val LIST_WIDTH = 360
        const val TALK = "Nr. 21 – Das Vorrecht schätzen"
    }
}
