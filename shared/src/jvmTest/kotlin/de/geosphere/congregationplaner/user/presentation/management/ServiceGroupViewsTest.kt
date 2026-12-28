package de.geosphere.congregationplaner.user.presentation.management

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.runComposeUiTest
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ServiceGroupViewsTest {
    private val north = ServiceGroup("g1", "Gruppe Nord")

    @Test
    fun `a new group is named and has nothing to delete`() = runComposeUiTest {
        val names = mutableListOf<String>()
        setContent {
            PreviewThemeWrapper {
                ServiceGroupPage(
                    editor = ServiceGroupEditorState(),
                    memberCount = 0,
                    isSaving = false,
                    errorMessage = null,
                    actions = ServiceGroupActions(onRename = { names += it }),
                )
            }
        }

        onNodeWithText("Speichern").assertIsNotEnabled()
        onNodeWithText("Dienstgruppe löschen").assertDoesNotExist()
        onNodeWithText("Name").performTextInput("Ost")
        assertEquals(listOf("Ost"), names)
    }

    @Test
    fun `an existing group is deleted only after the question`() = runComposeUiTest {
        var deleted = 0
        setContent {
            PreviewThemeWrapper {
                ServiceGroupPage(
                    editor = ServiceGroupEditorState(north.name, north),
                    memberCount = 5,
                    isSaving = false,
                    errorMessage = null,
                    actions = ServiceGroupActions(onDelete = { deleted++ }),
                )
            }
        }

        onNodeWithText("Dienstgruppe löschen").performClick()
        onNodeWithText(
            "„Gruppe Nord“ wird gelöscht. Ihre 5 Mitglieder bleiben erhalten, haben danach aber keine Dienstgruppe.",
        ).assertExists()
        assertEquals(0, deleted)
        onNodeWithText("Löschen").performClick()
        assertEquals(1, deleted)
    }

    @Test
    fun `group and task are chosen in the member editor`() = runComposeUiTest {
        var profile by mutableStateOf(
            MemberProfile(gender = Gender.MALE, baptized = true, appointment = Appointment.ELDER),
        )
        setContent {
            PreviewThemeWrapper {
                MemberServiceGroupFields(profile, listOf(north), enabled = true) { profile = it.normalized() }
            }
        }

        onNodeWithText("Helfer").assertDoesNotExist()
        onNodeWithText("Dienstgruppe: keine ▾").performClick()
        onNodeWithText("Gruppe Nord").performClick()
        assertEquals("g1", profile.serviceGroupId)

        onNodeWithText("Gruppenleiter").performClick()
        assertEquals(ServiceGroupRole.LEADER, profile.serviceGroupRole)
        onNodeWithText("Keine Aufgabe").performClick()
        assertEquals(null, profile.serviceGroupRole)
    }
}
