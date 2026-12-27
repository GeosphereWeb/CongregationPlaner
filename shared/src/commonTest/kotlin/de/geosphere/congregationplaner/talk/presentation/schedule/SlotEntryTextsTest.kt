package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_chairman_no_permission
import congregationplaner.shared.generated.resources.planning_chairmen_all_speakers
import congregationplaner.shared.generated.resources.planning_missing_members
import congregationplaner.shared.generated.resources.planning_no_chairmen
import congregationplaner.shared.generated.resources.planning_no_member_speakers
import congregationplaner.shared.generated.resources.planning_speaker_sources
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class SlotEntryTextsTest {
    @Test
    fun `the speaker hint names the missing permission first`() {
        val hint = speakerSupporting(canViewMembers = false, noSpeakers = true, speakerMissing = true)

        assertEquals(Res.string.planning_missing_members, hint)
    }

    @Test
    fun `the speaker hint says when nobody is marked as speaker or where one comes from`() {
        assertEquals(
            Res.string.planning_no_member_speakers,
            speakerSupporting(canViewMembers = true, noSpeakers = true, speakerMissing = true),
        )
        assertEquals(
            Res.string.planning_speaker_sources,
            speakerSupporting(canViewMembers = true, noSpeakers = false, speakerMissing = true),
        )
        assertNull(speakerSupporting(canViewMembers = true, noSpeakers = false, speakerMissing = false))
    }

    @Test
    fun `the chairman hint follows permission and the brothers available`() {
        assertEquals(
            Res.string.planning_chairman_no_permission,
            chairmanSupporting(false, noChairmen = true, noneSelectable = true),
        )
        assertEquals(
            Res.string.planning_no_chairmen,
            chairmanSupporting(true, noChairmen = true, noneSelectable = true),
        )
        assertEquals(
            Res.string.planning_chairmen_all_speakers,
            chairmanSupporting(true, noChairmen = false, noneSelectable = true),
        )
        assertNull(chairmanSupporting(true, noChairmen = false, noneSelectable = false))
    }
}
