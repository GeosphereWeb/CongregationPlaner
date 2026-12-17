package de.geosphere.congregationplaner.notification.domain.usecase

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseAuthRepository
import de.geosphere.congregationplaner.organization.domain.repository.CongregationSelectionStore
import de.geosphere.congregationplaner.talk.domain.model.OpenRequest
import de.geosphere.congregationplaner.talk.domain.model.openRequestsOf
import de.geosphere.congregationplaner.talk.domain.permission.TalkSchedulePermissionPolicy
import de.geosphere.congregationplaner.talk.domain.repository.SpeakerRequestRepository
import de.geosphere.congregationplaner.talk.domain.repository.TalkScheduleRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.number

/**
 * Result of the check: the requests whose „Erinnern am“ is due, and whether to remind now. Without due requests the
 * device removes a reminder that is still shown.
 */
data class RequestReminderCheck(val due: List<OpenRequest>, val remindNow: Boolean) {
    val title: String get() = "Anfragen nachfassen"

    /** One line per request, e.g. „Burger, Marc: Anruf 15.12. – nicht erreicht“. */
    val body: String
        get() = due.joinToString("\n") { open ->
            val name = open.speakerDisplayName ?: "Ohne Redner"
            val last = open.request.contactAttempts.maxByOrNull { it.date }
            if (last == null) {
                "$name: noch kein Kontakt"
            } else {
                "$name: ${last.kind.label} ${last.date.shortText()} – ${last.result.label.lowercase()}"
            }
        }
}

/**
 * Reminds talk planners of requests whose reminder date is today or past (CP-263). Helpers do not work on requests and
 * are not reminded. Like [CheckSpeakerRemindersUseCase]: once a day ([remindedOn]) and not before
 * [CheckSpeakerRemindersUseCase.REMIND_FROM_HOUR] o'clock.
 */
@Inject
class CheckRequestRemindersUseCase(
    private val auth: FirebaseAuthRepository,
    private val selection: CongregationSelectionStore,
    private val users: UserRepository,
    private val requests: SpeakerRequestRepository,
    private val schedule: TalkScheduleRepository,
    private val policy: TalkSchedulePermissionPolicy,
) {
    suspend operator fun invoke(now: LocalDateTime, remindedOn: LocalDate?): Result<RequestReminderCheck> =
        runCatching {
            val uid = auth.currentUserId()
            val congregation = selection.load()?.ref
            val user = if (uid != null && congregation != null) users.observeUser(congregation, uid).first() else null
            if (congregation == null || user == null || !policy.canPlanTalks(user)) {
                RequestReminderCheck(emptyList(), remindNow = false)
            } else {
                val today = now.date
                val open = openRequestsOf(
                    requests.loadRequests(congregation),
                    schedule.observeAll(congregation).first(),
                    today,
                )
                val due = open.filter { it.reminderDue }
                RequestReminderCheck(
                    due = due,
                    remindNow = due.isNotEmpty() &&
                        remindedOn != today &&
                        now.hour >= CheckSpeakerRemindersUseCase.REMIND_FROM_HOUR,
                )
            }
        }
}

private fun LocalDate.shortText(): String =
    "${day.toString().padStart(2, '0')}.${month.number.toString().padStart(2, '0')}."
