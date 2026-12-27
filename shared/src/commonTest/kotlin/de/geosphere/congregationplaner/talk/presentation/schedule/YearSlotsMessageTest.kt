package de.geosphere.congregationplaner.talk.presentation.schedule

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.planning_many_dates
import congregationplaner.shared.generated.resources.planning_many_dates_dative
import congregationplaner.shared.generated.resources.planning_one_date
import congregationplaner.shared.generated.resources.planning_time_changed
import congregationplaner.shared.generated.resources.planning_time_unchanged
import congregationplaner.shared.generated.resources.planning_year_all_exist
import congregationplaner.shared.generated.resources.planning_year_created
import congregationplaner.shared.generated.resources.planning_year_created_some
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.usecase.YearSlotsResult
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

class YearSlotsMessageTest {
    @Test
    fun `all slots are new`() {
        assertEquals(
            UiText(Res.string.planning_year_created, listOf(UiText(Res.string.planning_many_dates, listOf(52)), 2026)),
            yearSlotsMessage(2026, YearSlotsResult(52, 0)),
        )
        assertEquals(
            UiText(Res.string.planning_year_created, listOf(UiText(Res.string.planning_one_date), 2026)),
            yearSlotsMessage(2026, YearSlotsResult(1, 0)),
        )
    }

    @Test
    fun `some slots existed already`() {
        assertEquals(
            UiText(
                Res.string.planning_year_created_some,
                listOf(UiText(Res.string.planning_many_dates, listOf(51)), 2026, 1),
            ),
            yearSlotsMessage(2026, YearSlotsResult(51, 1)),
        )
    }

    @Test
    fun `nothing is new`() {
        assertEquals(
            UiText(
                Res.string.planning_year_all_exist,
                listOf(2026, UiText(Res.string.planning_many_dates, listOf(52))),
            ),
            yearSlotsMessage(2026, YearSlotsResult(0, 52)),
        )
        assertEquals(
            UiText(Res.string.planning_year_all_exist, listOf(2026, UiText(Res.string.planning_one_date))),
            yearSlotsMessage(2026, YearSlotsResult(0, 1)),
        )
    }

    @Test
    fun `year time message names the count and the time`() {
        val time = LocalTime(9, 30)
        assertEquals(
            UiText(
                Res.string.planning_time_changed,
                listOf(UiText(Res.string.planning_many_dates_dative, listOf(52)), 2027, "09:30"),
            ),
            yearTimeMessage(2027, 52, time),
        )
        assertEquals(
            UiText(Res.string.planning_time_changed, listOf(UiText(Res.string.planning_one_date), 2027, "09:30")),
            yearTimeMessage(2027, 1, time),
        )
        assertEquals(UiText(Res.string.planning_time_unchanged, listOf(2027, "09:30")), yearTimeMessage(2027, 0, time))
    }
}
