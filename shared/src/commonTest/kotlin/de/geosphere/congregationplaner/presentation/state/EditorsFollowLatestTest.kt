package de.geosphere.congregationplaner.presentation.state

import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.presentation.CongregationMetadataUiState
import de.geosphere.congregationplaner.congregation.presentation.following
import de.geosphere.congregationplaner.event.domain.model.EventType
import de.geosphere.congregationplaner.event.domain.model.SpecialEvent
import de.geosphere.congregationplaner.event.presentation.EventTypeEditorState
import de.geosphere.congregationplaner.event.presentation.SpecialEventEditorState
import de.geosphere.congregationplaner.event.presentation.following
import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import de.geosphere.congregationplaner.organization.presentation.management.OrgUnitEditorState
import de.geosphere.congregationplaner.organization.presentation.management.following
import de.geosphere.congregationplaner.talk.domain.model.ExternalCircuit
import de.geosphere.congregationplaner.talk.domain.model.ExternalDirectory
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.model.VisitingSpeaker
import de.geosphere.congregationplaner.talk.domain.model.WeekEvent
import de.geosphere.congregationplaner.talk.presentation.directory.ExternalDirectoryEditor
import de.geosphere.congregationplaner.talk.presentation.directory.following
import de.geosphere.congregationplaner.talk.presentation.reference.TalkEditorState
import de.geosphere.congregationplaner.talk.presentation.reference.WeekEventEditorState
import de.geosphere.congregationplaner.talk.presentation.reference.following
import de.geosphere.congregationplaner.talk.presentation.reference.latestFrom
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.presentation.management.MemberEditorState
import de.geosphere.congregationplaner.user.presentation.management.following
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

/** Jeder Editor übernimmt Änderungen von außen nur ohne eigene Änderungen und ohne laufendes Speichern (CP-218). */
class EditorsFollowLatestTest {
    @Test
    fun `event type editor`() {
        val old = EventType("t", "Alt")
        val new = old.copy(name = "Neu")
        val clean = EventTypeEditorState(old, old)
        assertEquals(EventTypeEditorState(new, new), clean.following(listOf(new), isSaving = false))
        assertSame(clean, clean.following(listOf(new), isSaving = true))
        val dirty = clean.copy(type = old.copy(name = "Meins"))
        assertSame(dirty, dirty.following(listOf(new), isSaving = false))
    }

    @Test
    fun `special event editor`() {
        val old = SpecialEvent("e", "Alt", LocalDate(2026, 12, 6))
        val new = old.copy(title = "Neu")
        val clean = SpecialEventEditorState(old, old)
        assertEquals(SpecialEventEditorState(new, new), clean.following(listOf(new), isSaving = false))
        val dirty = clean.copy(event = old.copy(title = "Meins"))
        assertSame(dirty, dirty.following(listOf(new), isSaving = false))
    }

    @Test
    fun `week event editor`() {
        val old = WeekEvent("w", "Alt")
        val new = old.copy(name = "Neu", cancelsTalk = true)
        val clean = WeekEventEditorState(old.name, old.cancelsTalk, old)
        assertEquals(WeekEventEditorState("Neu", true, new), clean.following(listOf(new), isSaving = false))
        val dirty = clean.copy(name = "Meins")
        assertSame(dirty, dirty.following(listOf(new), isSaving = false))
    }

    @Test
    fun `talk editor`() {
        val old = Talk(7, "Alt")
        val new = Talk(7, "Neu")
        val clean = TalkEditorState("7", old)
        assertEquals(new, clean.latestFrom(listOf(new), isSaving = false))
        assertNull(clean.copy(versions = listOf(TalkVersion("Meins"))).latestFrom(listOf(new), isSaving = false))
        assertNull(clean.latestFrom(listOf(new), isSaving = true))
    }

    @Test
    fun `org unit editor`() {
        val old = OrgUnit("u", "Alt")
        val new = old.copy(name = "Neu")
        assertEquals(OrgUnitEditorState(new), OrgUnitEditorState(old).following(listOf(new), isSaving = false))
        val dirty = OrgUnitEditorState(old.copy(name = "Meins"), old)
        assertSame(dirty, dirty.following(listOf(new), isSaving = false))
    }

    @Test
    fun `congregation editor`() {
        val old = CongregationMetadata("c", "Alt")
        val new = old.copy(name = "Neu")
        val clean = CongregationMetadataUiState(editor = old, editorOriginal = old)
        assertEquals(clean.copy(editor = new, editorOriginal = new), clean.following(listOf(new)))
        val saving = clean.copy(isSaving = true)
        assertSame(saving, saving.following(listOf(new)))
        val dirty = clean.copy(editor = old.copy(name = "Meins"))
        assertSame(dirty, dirty.following(listOf(new)))
    }

    @Test
    fun `member editor`() {
        val old = AppUser("m", profile = MemberProfile(lastName = "Alt"))
        val new = old.copy(profile = MemberProfile(lastName = "Neu"))
        val clean = MemberEditorState(old.profile, old)
        assertEquals(MemberEditorState(new.profile, new), clean.following(listOf(new), isSaving = false))
        val dirty = clean.copy(profile = MemberProfile(lastName = "Meins"))
        assertSame(dirty, dirty.following(listOf(new), isSaving = false))
        val newPerson = MemberEditorState()
        assertSame(newPerson, newPerson.following(listOf(new), isSaving = false))
    }

    @Test
    fun `directory editor`() {
        val circuit = ExternalCircuit("k", "Alt")
        val speaker = VisitingSpeaker("s", "v", "Alt", talkNumbers = listOf(1))
        val newSpeaker = speaker.copy(lastName = "Neu", talkNumbers = listOf(1, 2))
        val directory = ExternalDirectory(listOf(circuit.copy(name = "Neu")), speakers = listOf(newSpeaker))
        assertEquals(
            ExternalDirectoryEditor.Circuit(circuit.copy(name = "Neu"), circuit.copy(name = "Neu")),
            ExternalDirectoryEditor.Circuit(circuit, circuit).following(directory, isSaving = false),
        )
        assertEquals(
            ExternalDirectoryEditor.Speaker(newSpeaker, "1, 2", newSpeaker),
            ExternalDirectoryEditor.Speaker(speaker, "1", speaker).following(directory, isSaving = false),
        )
        val saving = ExternalDirectoryEditor.Circuit(circuit, circuit)
        assertSame(saving, saving.following(directory, isSaving = true))
    }
}
