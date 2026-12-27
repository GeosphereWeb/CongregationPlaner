package de.geosphere.congregationplaner.talk.presentation.requests

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.request_revert
import congregationplaner.shared.generated.resources.request_to_slot
import de.geosphere.congregationplaner.presentation.text.resolve
import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.RequestStep
import de.geosphere.congregationplaner.talk.domain.model.SpeakerRequest
import de.geosphere.congregationplaner.talk.domain.model.StepState
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.canRevert
import de.geosphere.congregationplaner.talk.domain.model.openStep
import de.geosphere.congregationplaner.talk.domain.model.steps
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.icon.checkIcon
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.stringResource

/**
 * The three steps of a request as one row: done steps get a mint check, the open step is gold, the rest stays muted.
 * The detail under an assigned date is tappable and opens the slot.
 */
@Composable
internal fun RequestSteps(
    open: OpenRequest,
    onOpenSlot: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    onRevert: ((RequestStep) -> Unit)? = null,
) {
    val steps = open.steps()
    val current = open.openStep
    Row(modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, state ->
            StepColumn(
                open = open,
                state = state,
                isCurrent = state.step == current,
                isLast = index == steps.lastIndex,
                onOpenSlot = onOpenSlot,
                onRevert = onRevert?.takeIf { open.canRevert(state.step) }?.let { revert -> { revert(state.step) } },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun StepColumn(
    open: OpenRequest,
    state: StepState,
    isCurrent: Boolean,
    isLast: Boolean,
    onOpenSlot: (LocalDate) -> Unit,
    onRevert: (() -> Unit)?,
    modifier: Modifier,
) {
    val accent = when {
        state.done -> NightColors.Mint
        isCurrent -> NightColors.Gold
        else -> NightColors.OnBackgroundMuted
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        // A tap on a done step offers to take it back.
        val revertLabel = stringResource(Res.string.request_revert)
        Column(
            if (onRevert != null) {
                Modifier.clickable(role = Role.Button, onClickLabel = revertLabel, onClick = onRevert)
            } else {
                Modifier
            },
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(Modifier.height(20.dp), verticalAlignment = Alignment.CenterVertically) {
                StepDot(done = state.done, isCurrent = isCurrent)
                if (!isLast) {
                    Box(
                        Modifier.weight(1f).padding(horizontal = 6.dp).height(2.dp)
                            .background(if (state.done) NightColors.Mint else NightColors.BorderStrong),
                    )
                }
            }
            Text(
                stringResource(stepLabel(state.step)),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                color = if (state.done || isCurrent) accent else NightColors.OnBackgroundMuted,
            )
        }
        val slotLabel = stringResource(Res.string.request_to_slot)
        stepDetail(open, state)?.let { detail ->
            val slotDate = open.slot?.date?.takeIf { state.done && state.step == RequestStep.DATE_ASSIGNED }
            Text(
                detail.resolve(),
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrent) NightColors.Gold else NightColors.OnBackgroundMuted,
                modifier = if (slotDate != null) {
                    Modifier.clickable(role = Role.Button, onClickLabel = slotLabel) { onOpenSlot(slotDate) }
                } else {
                    Modifier
                },
            )
        }
    }
}

@Composable
private fun StepDot(done: Boolean, isCurrent: Boolean) {
    val shape = CircleShape
    when {
        done -> Box(
            Modifier.size(18.dp).background(NightColors.Mint, shape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(checkIcon, contentDescription = null, tint = NightColors.Background, modifier = Modifier.size(12.dp))
        }
        isCurrent -> Box(
            Modifier.size(18.dp).border(2.dp, NightColors.Gold, shape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(6.dp).background(NightColors.Gold, shape))
        }
        else -> Box(Modifier.size(18.dp).border(2.dp, NightColors.BorderStrong, shape).background(Color.Transparent))
    }
}

private val previewSlot = TalkSlot(LocalDate(2027, 1, 17), LocalTime(10, 0), speakerLastName = "Huber", requestId = "r")
private val previewReached = ContactAttempt(LocalDate(2026, 12, 15), ContactKind.CALL, ContactResult.REACHED)
private val previewMissed = ContactAttempt(LocalDate(2026, 12, 16), ContactKind.WHATSAPP, ContactResult.NOT_REACHED)

private val previewRequest = SpeakerRequest("r", LocalDate(2026, 11, 28), speakerLastName = "Huber")

private fun previewOpen(attempts: List<ContactAttempt>, slot: TalkSlot?) = OpenRequest(
    previewRequest.copy(contactAttempts = attempts),
    slot,
    needsFollowUp = false,
    datePassed = false,
)

@ThemePreviews
@Composable
private fun RequestStepsPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        RequestSteps(previewOpen(emptyList(), null), {})
        RequestSteps(previewOpen(listOf(previewMissed, previewMissed), null), {})
        RequestSteps(previewOpen(listOf(previewReached), null), {})
        // Skipped contact: the assigned date moves to the front.
        RequestSteps(previewOpen(listOf(previewMissed), previewSlot), {})
        RequestSteps(previewOpen(listOf(previewReached), previewSlot), {})
    }
}
