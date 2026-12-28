package de.geosphere.congregationplaner.congregation.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.cong_different_times
import congregationplaner.shared.generated.resources.cong_next_years
import congregationplaner.shared.generated.resources.cong_year_midweek_day
import congregationplaner.shared.generated.resources.cong_year_midweek_time
import congregationplaner.shared.generated.resources.cong_year_weekend_day
import congregationplaner.shared.generated.resources.cong_year_weekend_time
import de.geosphere.congregationplaner.congregation.domain.model.CongregationMetadata
import de.geosphere.congregationplaner.congregation.domain.model.MeetingTimes
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import org.jetbrains.compose.resources.stringResource
import kotlin.time.Clock

private const val PLANNED_YEARS_AHEAD = 2

@Composable
internal fun rememberCurrentYear(): Int = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()).year }

/**
 * Allows different meeting times for each of the next two calendar years (e.g. for talk planning).
 */
@Composable
internal fun YearlyMeetingTimesEditor(congregation: CongregationMetadata, onChange: (CongregationMetadata) -> Unit) {
    val currentYear = rememberCurrentYear()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(Res.string.cong_next_years), style = MaterialTheme.typography.titleSmall)
        for (year in (currentYear + 1)..(currentYear + PLANNED_YEARS_AHEAD)) {
            val override = congregation.yearlyMeetingTimes[year]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = override != null,
                    onCheckedChange = { checked ->
                        val times = congregation.yearlyMeetingTimes
                        onChange(
                            congregation.copy(
                                yearlyMeetingTimes = if (checked) {
                                    times + (year to congregation.defaultMeetingTimes)
                                } else {
                                    times - year
                                },
                            ),
                        )
                    },
                )
                Text(stringResource(Res.string.cong_different_times, year.toString()))
            }
            if (override != null) {
                fun update(times: MeetingTimes) =
                    onChange(congregation.copy(yearlyMeetingTimes = congregation.yearlyMeetingTimes + (year to times)))
                WeekdaySelector(
                    stringResource(Res.string.cong_year_midweek_day, year.toString()),
                    override.midweekWeekday,
                ) {
                    update(override.copy(midweekWeekday = it))
                }
                MeetingTimeInput(
                    stringResource(Res.string.cong_year_midweek_time, year.toString()),
                    override.midweekTime,
                ) {
                    update(override.copy(midweekTime = it))
                }
                WeekdaySelector(
                    stringResource(Res.string.cong_year_weekend_day, year.toString()),
                    override.weekendWeekday,
                ) {
                    update(override.copy(weekendWeekday = it))
                }
                MeetingTimeInput(
                    stringResource(Res.string.cong_year_weekend_time, year.toString()),
                    override.weekendTime,
                ) {
                    update(override.copy(weekendTime = it))
                }
            }
        }
    }
}

@ThemePreviews
@Composable
private fun YearlyMeetingTimesEditorPreview() = PreviewThemeWrapper {
    val year = rememberCurrentYear() + 1
    YearlyMeetingTimesEditor(
        congregation = CongregationMetadata(name = "Musterstadt", yearlyMeetingTimes = mapOf(year to MeetingTimes())),
        onChange = {},
    )
}
