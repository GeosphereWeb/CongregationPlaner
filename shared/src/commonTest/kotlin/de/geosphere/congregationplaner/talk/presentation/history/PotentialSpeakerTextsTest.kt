package de.geosphere.congregationplaner.talk.presentation.history

import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PotentialSpeakerTextsTest {
    @Test
    fun `ranking in half stars is shown as stars out of five`() {
        assertEquals("★ 4 / 5", rankingText(8))
        assertEquals("★ 3,5 / 5", rankingText(7))
        assertEquals("★ 0,5 / 5", rankingText(1))
    }

    @Test
    fun `no ranking shows nothing`() {
        assertNull(rankingText(0))
    }

    @Test
    fun `subtitle joins congregation and rating`() {
        val speaker = PotentialSpeaker(RequestTarget(1), "Berg, Lea", "Altdorf", null, 0, 7, SpeakerContact())

        assertEquals("Altdorf · ★ 3,5 / 5", subtitleText(speaker))
        assertEquals("Altdorf", subtitleText(speaker.copy(ranking = 0)))
        assertNull(subtitleText(speaker.copy(congregation = null, ranking = 0)))
    }

    @Test
    fun `the hint tells loading and failure apart from no speaker`() {
        assertEquals("Redner werden geladen …", potentialSpeakersHint(SpeakerLoadStatus.LOADING, isEmpty = true))
        assertEquals(
            "Redner konnten nicht geladen werden.",
            potentialSpeakersHint(SpeakerLoadStatus.FAILED, isEmpty = true),
        )
        assertEquals(
            "Kein Redner hat diesen Vortrag in seiner Liste.",
            potentialSpeakersHint(SpeakerLoadStatus.LOADED, isEmpty = true),
        )
        assertNull(potentialSpeakersHint(SpeakerLoadStatus.LOADED, isEmpty = false))
    }
}
