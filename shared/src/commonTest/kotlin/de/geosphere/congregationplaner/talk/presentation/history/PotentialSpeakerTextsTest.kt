package de.geosphere.congregationplaner.talk.presentation.history

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_ranking
import congregationplaner.shared.generated.resources.history_ranking_half
import congregationplaner.shared.generated.resources.history_speakers_failed
import congregationplaner.shared.generated.resources.history_speakers_loading
import congregationplaner.shared.generated.resources.history_speakers_none
import congregationplaner.shared.generated.resources.history_subtitle
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PotentialSpeakerTextsTest {
    @Test
    fun `ranking in half stars is shown as stars out of five`() {
        assertEquals(UiText(Res.string.history_ranking, listOf(4, 5)), rankingText(8))
        assertEquals(UiText(Res.string.history_ranking_half, listOf(3, 5)), rankingText(7))
        assertEquals(UiText(Res.string.history_ranking_half, listOf(0, 5)), rankingText(1))
    }

    @Test
    fun `no ranking shows nothing`() {
        assertNull(rankingText(0))
    }

    @Test
    fun `subtitle joins congregation and rating`() {
        val speaker = PotentialSpeaker(RequestTarget(1), "Berg, Lea", "Altdorf", null, 0, 7, SpeakerContact())

        val altdorf = UiText(Res.string.raw_text, listOf("Altdorf"))
        val rating = UiText(Res.string.history_ranking_half, listOf(3, 5))

        assertEquals(UiText(Res.string.history_subtitle, listOf(altdorf, rating)), subtitleText(speaker))
        assertEquals(altdorf, subtitleText(speaker.copy(ranking = 0)))
        assertEquals(rating, subtitleText(speaker.copy(congregation = null)))
        assertNull(subtitleText(speaker.copy(congregation = null, ranking = 0)))
    }

    @Test
    fun `the hint tells loading and failure apart from no speaker`() {
        assertEquals(
            UiText(Res.string.history_speakers_loading),
            potentialSpeakersHint(SpeakerLoadStatus.LOADING, isEmpty = true),
        )
        assertEquals(
            UiText(Res.string.history_speakers_failed),
            potentialSpeakersHint(SpeakerLoadStatus.FAILED, isEmpty = true),
        )
        assertEquals(
            UiText(Res.string.history_speakers_none),
            potentialSpeakersHint(SpeakerLoadStatus.LOADED, isEmpty = true),
        )
        assertNull(potentialSpeakersHint(SpeakerLoadStatus.LOADED, isEmpty = false))
    }
}
