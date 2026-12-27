package de.geosphere.congregationplaner.talk.presentation.history

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_group_never
import congregationplaner.shared.generated.resources.history_group_times
import congregationplaner.shared.generated.resources.history_title_expired
import congregationplaner.shared.generated.resources.history_title_unlisted
import congregationplaner.shared.generated.resources.history_title_valid_from
import congregationplaner.shared.generated.resources.recency_never
import congregationplaner.shared.generated.resources.recency_with_count
import congregationplaner.shared.generated.resources.recency_years
import congregationplaner.shared.generated.resources.talk_pause_between
import congregationplaner.shared.generated.resources.talk_pause_congregation
import congregationplaner.shared.generated.resources.talk_pause_country
import congregationplaner.shared.generated.resources.talk_pause_until
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkHistoryEntry
import de.geosphere.congregationplaner.talk.domain.model.TalkPause
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import de.geosphere.congregationplaner.talk.domain.usecase.BuildTalkHistoryOverviewUseCase
import de.geosphere.congregationplaner.talk.domain.usecase.FrequencyGroup
import de.geosphere.congregationplaner.talk.domain.usecase.SpeakerTalkDays
import de.geosphere.congregationplaner.talk.domain.usecase.TalkHistoryRow
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class TalkHistoryTextsTest {
    @Test
    fun `the days of a speaker are listed with weekday`() {
        val days = SpeakerTalkDays(1, Talk(1, "Eins"), listOf(LocalDate(2026, 10, 25), LocalDate(2026, 11, 8)))

        assertEquals("So, 25.10.2026, So, 08.11.2026", days.daysText(listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So")))
    }

    @Test
    fun `group titles name the count or that it was never held`() {
        assertEquals(UiText(Res.string.history_group_times, listOf(3)), FrequencyGroup(3, emptyList()).title)
        assertEquals(UiText(Res.string.history_group_never), FrequencyGroup(0, emptyList()).title)
    }

    @Test
    fun `talks without history count as never held`() {
        val overview = BuildTalkHistoryOverviewUseCase()(
            listOf(Talk(1, "Eins"), Talk(2, "Zwei"), Talk(3, "Drei")),
            listOf(TalkHistoryEntry(2, listOf(LocalDate(2026, 1, 4)))),
        )

        assertEquals(2, TalkHistoryUiState(overview = overview).neverHeldCount)
    }

    @Test
    fun `while searching the header shows only the search field`() {
        assertTrue(TalkHistoryUiState().showsHeaderExtras)
        assertFalse(TalkHistoryUiState(isSearching = true).showsHeaderExtras)
    }

    @Test
    fun `a free talk or one outside the list has no blocked reason`() {
        assertNull(blockedReason(Talk(1, "Eins"), LocalDate(2026, 12, 6)))
        assertNull(blockedReason(null, LocalDate(2026, 12, 6)))
    }

    @Test
    fun `a congregation pause names the congregation and the period`() {
        val talk = Talk(1, "Eins").copy(congregationPause = TalkPause(LocalDate(2027, 1, 1), LocalDate(2027, 5, 31)))

        assertEquals(
            UiText(
                Res.string.talk_pause_congregation,
                listOf(UiText(Res.string.talk_pause_between, listOf("01.01.2027", "31.05.2027"))),
            ),
            blockedReason(talk, LocalDate(2027, 2, 1)),
        )
    }

    @Test
    fun `a country pause comes before the congregation pause`() {
        val talk = Talk(1, "Eins").copy(
            pause = TalkPause(to = LocalDate(2027, 5, 31)),
            congregationPause = TalkPause(LocalDate(2027, 1, 1), LocalDate(2027, 5, 31)),
        )

        assertEquals(
            UiText(Res.string.talk_pause_country, listOf(UiText(Res.string.talk_pause_until, listOf("31.05.2027")))),
            blockedReason(talk, LocalDate(2027, 2, 1)),
        )
    }

    @Test
    fun `a title that starts later names the start`() {
        val talk = Talk(1, listOf(TalkVersion("Eins", validFrom = LocalDate(2027, 3, 1))))

        assertEquals(
            UiText(Res.string.history_title_valid_from, listOf("01.03.2027")),
            blockedReason(talk, LocalDate(2027, 1, 5)),
        )
    }

    @Test
    fun `a title that ended names the first day without it`() {
        val talk = Talk(1, listOf(TalkVersion("Eins", validTo = LocalDate(2026, 12, 31))))

        assertEquals(
            UiText(Res.string.history_title_expired, listOf("01.01.2027")),
            blockedReason(talk, LocalDate(2027, 1, 5)),
        )
        assertNull(blockedReason(talk, LocalDate(2026, 12, 31)))
    }

    @Test
    fun `a talk without any title is not in the list`() {
        assertEquals(
            UiText(Res.string.history_title_unlisted),
            blockedReason(Talk(1, emptyList()), LocalDate(2027, 1, 5)),
        )
    }

    @Test
    fun `a gap between two titles names the next start`() {
        val talk = Talk(
            1,
            listOf(
                TalkVersion("Alt", validTo = LocalDate(2026, 12, 31)),
                TalkVersion("Neu", validFrom = LocalDate(2027, 3, 1)),
            ),
        )

        assertEquals(
            UiText(Res.string.history_title_valid_from, listOf("01.03.2027")),
            blockedReason(talk, LocalDate(2027, 1, 5)),
        )
    }

    @Test
    fun `a history row badge counts all held days`() {
        val today = LocalDate(2026, 11, 25)
        val days = listOf(LocalDate(2019, 3, 10), LocalDate(2021, 11, 2))
        val held = TalkHistoryRow(Talk(1, "Eins"), TalkHistoryEntry(1, days))

        assertEquals(
            UiText(Res.string.recency_with_count, listOf(UiText(Res.string.recency_years, listOf(5)), 2)),
            held.badge(today).label,
        )
        assertEquals(UiText(Res.string.recency_never), TalkHistoryRow(Talk(2, "Zwei"), null).badge(today).label)
    }

    @Test
    fun `only an inactive talk counts as inactive`() {
        assertTrue(
            isInactive(Talk(2, listOf(TalkVersion("Zwei", validTo = LocalDate(2000, 1, 1)))), LocalDate(2026, 12, 6)),
        )
        assertFalse(isInactive(Talk(1, "Eins"), LocalDate(2026, 12, 6)))
        assertFalse(isInactive(null, LocalDate(2026, 12, 6)))
    }
}
