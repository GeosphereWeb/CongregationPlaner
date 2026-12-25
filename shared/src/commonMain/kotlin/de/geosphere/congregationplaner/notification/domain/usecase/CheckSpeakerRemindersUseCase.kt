package de.geosphere.congregationplaner.notification.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.minus
import kotlinx.datetime.number
import kotlinx.datetime.plus

/**
 * Result of the check: the slots whose speaker is not informed yet and whether to remind now. Without open slots the
 * device removes a still visible reminder.
 */
data class SpeakerReminderCheck(val open: List<TalkSlot>, val remindNow: Boolean) {
    val title: String get() = "Redner informieren"

    /** E.g. "22.11.2026: Muster, Max ist noch nicht informiert.", one line per open slot. */
    val body: String
        get() = open.joinToString("\n") { slot ->
            val speaker = slot.speakerDisplayName ?: "Der Redner"
            if (slot.isRequested) {
                "${slot.date.dayText()}: Anfrage bei $speaker noch offen."
            } else {
                "${slot.date.dayText()}: $speaker ist noch nicht informiert."
            }
        }
}

/**
 * Reminds talk planners and helpers to inform the speaker (CP-167): from the Monday of the talk week to the talk day,
 * as long as the slot has a speaker, is not cancelled and not "informed". Reminds once a day ([remindedOn] is the day
 * of the last reminder) and not before [REMIND_FROM_HOUR] o'clock.
 */
@Inject
class CheckSpeakerRemindersUseCase(
    private val auth: FirebaseAuthRepository,
    private val selection: CongregationSelectionStore,
    private val users: UserRepository,
    private val schedule: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(now: LocalDateTime, remindedOn: LocalDate?): Result<SpeakerReminderCheck> =
        runCatching {
            val uid = auth.currentUserId()
            val congregation = selection.load()?.ref
            val user = if (uid != null && congregation != null) users.observeUser(congregation, uid).first() else null
            if (congregation == null || user == null || !policy.canConfirmSpeaker(user)) {
                SpeakerReminderCheck(emptyList(), remindNow = false)
            } else {
                val today = now.date
                // The week may cross the turn of the year.
                val years = setOf(today.year, today.plus(DatePeriod(days = DAYS_AHEAD)).year)
                val slots = years.flatMap { schedule.observeYear(congregation, it).first() }
                val open = slots.filter { it.needsReminder(today) }.sortedBy { it.date }
                SpeakerReminderCheck(
                    open = open,
                    remindNow = open.isNotEmpty() && remindedOn != today && now.hour >= REMIND_FROM_HOUR,
                )
            }
        }

    companion object {
        /** At 8 o'clock at the earliest so that nobody is woken at night. */
        const val REMIND_FROM_HOUR = 8
        private const val DAYS_AHEAD = 6
    }
}

/** From the Monday of the week of the slot to the slot itself, with speaker, not cancelled, not informed. */
internal fun TalkSlot.needsReminder(today: LocalDate): Boolean {
    val monday = date.minus(DatePeriod(days = date.dayOfWeek.isoDayNumber - 1))
    return today in monday..date && hasSpeaker && !talkCancelled && !confirmed
}

private fun LocalDate.dayText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}.$year"
