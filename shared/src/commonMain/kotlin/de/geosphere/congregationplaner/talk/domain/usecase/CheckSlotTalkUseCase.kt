package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkSlot
import de.geosphere.congregationplaner.talk.domain.model.asOf
import dev.zacsweers.metro.Inject

/**
 * Wie der Vortrag eines Termins zur Vortragsliste passt.
 *
 * @param outdatedTitle Der Titel, der am Tag des Termins gilt, wenn er vom gespeicherten abweicht; sonst `null`.
 * @param inactiveNumber Die Nummer, wenn der Vortrag am Tag des Termins in der Landesliste nicht gilt; sonst `null`.
 * @param disabledNumber Die Nummer, wenn der Vortrag gilt, die Versammlung ihn am Tag aber pausiert hat; sonst `null`.
 * @param talksOnDate Die Vortragsliste mit den Titeln, die am Tag des Termins gelten (für die Auswahl).
 */
data class SlotTalkCheck(
    val outdatedTitle: String? = null,
    val inactiveNumber: Int? = null,
    val disabledNumber: Int? = null,
    val talksOnDate: List<Talk> = emptyList(),
)

/**
 * Prüft den Vortrag eines Termins gegen die Vortragsliste (ADR-0046). Frei eingetragene Vorträge und Nummern, die nicht
 * mehr in der Liste stehen, gelten nie als veraltet.
 */
@Inject
class CheckSlotTalkUseCase {
    operator fun invoke(slot: TalkSlot, talks: List<Talk>): SlotTalkCheck {
        val talk = talks.firstOrNull { it.number == slot.talkNumber }
        // The country wins: a congregation can not switch a talk back on that the country made inactive.
        val inactive = talk != null && !talk.isListedOn(slot.date)
        return SlotTalkCheck(
            outdatedTitle = talk?.titleOn(slot.date)?.takeIf { it != slot.talkTitle },
            inactiveNumber = talk?.number?.takeIf { inactive },
            disabledNumber = talk?.takeIf { !inactive && !it.isAvailableOn(slot.date) }?.number,
            talksOnDate = talks.asOf(slot.date),
        )
    }
}
