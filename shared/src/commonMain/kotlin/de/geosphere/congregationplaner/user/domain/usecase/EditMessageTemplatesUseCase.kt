package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.model.isValidTemplateList
import dev.zacsweers.metro.Inject

/** Eine Änderung an der Liste der eigenen WhatsApp-Vorlagen; [index] ist die Stelle in der Liste. */
sealed interface MessageTemplateEdit {
    data class Add(val template: MessageTemplate) : MessageTemplateEdit

    data class Change(val index: Int, val template: MessageTemplate) : MessageTemplateEdit

    data class Remove(val index: Int) : MessageTemplateEdit

    /** Die Vorlage wird Standard, indem sie an die erste Stelle rückt. */
    data class MakeDefault(val index: Int) : MessageTemplateEdit

    /** Die Vorlage an [from] rückt an [to]; Stelle 0 ist Standard. */
    data class Move(val from: Int, val to: Int) : MessageTemplateEdit
}

/**
 * Wendet eine [MessageTemplateEdit] auf die Vorlagen an: höchstens [MessageTemplate.MAX_TEMPLATES], mindestens eine,
 * Name und Text auf ihre Länge gekürzt. Was die Regeln nicht erlauben, ändert nichts.
 */
@Inject
class EditMessageTemplatesUseCase {
    operator fun invoke(templates: List<MessageTemplate>, edit: MessageTemplateEdit): List<MessageTemplate> =
        when (edit) {
            is MessageTemplateEdit.Add -> if (canAdd(templates)) templates + edit.template.withinLimits() else templates
            is MessageTemplateEdit.Change ->
                templates.mapIndexed { i, current -> if (i == edit.index) edit.template.withinLimits() else current }
            is MessageTemplateEdit.Remove ->
                if (canRemove(templates)) templates.filterIndexed { i, _ -> i != edit.index } else templates
            is MessageTemplateEdit.MakeDefault -> templates.getOrNull(edit.index)
                ?.let { listOf(it) + templates.filterIndexed { i, _ -> i != edit.index } }
                ?: templates
            is MessageTemplateEdit.Move ->
                if (edit.from in templates.indices && edit.to in templates.indices) {
                    templates.toMutableList().apply { add(edit.to, removeAt(edit.from)) }
                } else {
                    templates
                }
        }

    fun canAdd(templates: List<MessageTemplate>): Boolean = templates.size < MessageTemplate.MAX_TEMPLATES

    fun canRemove(templates: List<MessageTemplate>): Boolean = templates.size > 1

    /** Lassen sich die Vorlagen so speichern (siehe [SaveMessageTemplatesUseCase])? */
    fun isValid(templates: List<MessageTemplate>): Boolean =
        templates.map { it.copy(name = it.name.trim(), text = it.text.trim()) }.isValidTemplateList()

    /** Die vorbelegte Vorlage, die „Vorlage hinzufügen“ öffnet; nummeriert nach den vorhandenen. */
    fun newTemplate(templates: List<MessageTemplate>): MessageTemplate =
        MessageTemplate("Vorlage ${templates.size + 1}", "Hallo {Vorname}, ")

    private fun MessageTemplate.withinLimits() =
        copy(name = name.take(MessageTemplate.MAX_NAME_LENGTH), text = text.take(MessageTemplate.MAX_TEXT_LENGTH))
}
