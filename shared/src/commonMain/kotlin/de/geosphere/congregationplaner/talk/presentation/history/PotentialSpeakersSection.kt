package de.geosphere.congregationplaner.talk.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.history_create_request
import congregationplaner.shared.generated.resources.history_own_speakers
import congregationplaner.shared.generated.resources.history_possible_speakers
import de.geosphere.congregationplaner.HostPlatform
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeaker
import de.geosphere.congregationplaner.talk.domain.model.PotentialSpeakers
import de.geosphere.congregationplaner.talk.domain.model.RequestTarget
import de.geosphere.congregationplaner.talk.domain.model.SpeakerContact
import de.geosphere.congregationplaner.talk.presentation.common.RecencyChip
import de.geosphere.congregationplaner.talk.presentation.common.SpeakerContactButton
import de.geosphere.congregationplaner.talk.presentation.common.contactMenuEntries
import de.geosphere.congregationplaner.talk.presentation.common.recencyBadgeOf
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.stringResource

/**
 * "Possible speakers" of a talk to invite (CP-213): external, below them own speakers. Planners ([canPlan]) can
 * contact them and create a request.
 */
@Composable
internal fun PotentialSpeakersSection(
    speakers: PotentialSpeakers,
    status: SpeakerLoadStatus,
    canPlan: Boolean,
    today: LocalDate,
    onCreateRequest: (RequestTarget) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HorizontalDivider()
        Text(stringResource(Res.string.history_possible_speakers), style = MaterialTheme.typography.titleSmall)
        potentialSpeakersHint(status, speakers.isEmpty)?.let {
            Text(it.resolve(), style = MaterialTheme.typography.bodySmall)
        }
        speakers.external.forEach { PotentialSpeakerRow(it, canPlan, today, onCreateRequest) }
        if (speakers.members.isNotEmpty()) {
            Text(stringResource(Res.string.history_own_speakers), style = MaterialTheme.typography.labelLarge)
            speakers.members.forEach { PotentialSpeakerRow(it, canPlan, today, onCreateRequest) }
        }
    }
}

@Composable
private fun PotentialSpeakerRow(
    speaker: PotentialSpeaker,
    canPlan: Boolean,
    today: LocalDate,
    onCreateRequest: (RequestTarget) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(speaker.name, style = MaterialTheme.typography.bodyLarge)
            subtitleText(speaker)?.let { Text(it.resolve(), style = MaterialTheme.typography.bodySmall) }
            RecencyChip(recencyBadgeOf(speaker.lastVisit, speaker.visitCount, today))
            if (canPlan) {
                TextButton(onClick = {
                    onCreateRequest(speaker.target)
                }) { Text(stringResource(Res.string.history_create_request)) }
            }
        }
        val entries = contactMenuEntries(speaker.contact, includeCalls = !HostPlatform.isDesktop)
        if (canPlan && entries.isNotEmpty()) SpeakerContactButton(entries)
    }
}

@ThemePreviews
@Composable
private fun PotentialSpeakersSectionPreview() = PreviewThemeWrapper {
    val today = LocalDate(2026, 12, 1)
    val speakers = PotentialSpeakers(
        external = listOf(
            PotentialSpeaker(
                RequestTarget(12, externalSpeakerId = "e1"),
                "Berg, Lea",
                "Altdorf",
                null,
                0,
                7,
                SpeakerContact(mobilePhone = "0170 1234567"),
            ),
            PotentialSpeaker(
                RequestTarget(12, externalSpeakerId = "e2"),
                "Huber, Paul",
                "Nord",
                LocalDate(2025, 3, 2),
                2,
                0,
                SpeakerContact(),
            ),
        ),
        members = listOf(
            PotentialSpeaker(
                RequestTarget(12, memberId = "m1"),
                "Muster, Max",
                null,
                LocalDate(2026, 10, 4),
                1,
                0,
                SpeakerContact(mobilePhone = "0171 7654321"),
            ),
        ),
    )
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
        val loaded = SpeakerLoadStatus.LOADED
        PotentialSpeakersSection(speakers, loaded, canPlan = true, today = today, onCreateRequest = {})
        PotentialSpeakersSection(speakers, loaded, canPlan = false, today = today, onCreateRequest = {})
        PotentialSpeakersSection(PotentialSpeakers(), loaded, canPlan = true, today = today, onCreateRequest = {})
        val failed = SpeakerLoadStatus.FAILED
        PotentialSpeakersSection(PotentialSpeakers(), failed, canPlan = true, today = today, onCreateRequest = {})
    }
}
