package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.model.isValidTemplateList
import dev.zacsweers.metro.Inject

/** A change to the list of the user's own WhatsApp templates; [index] is the position in the list. */
sealed interface MessageTemplateEdit {
    data class Add(val template: MessageTemplate) : MessageTemplateEdit

    data class Change(val index: Int, val template: MessageTemplate) : MessageTemplateEdit

    data class Remove(val index: Int) : MessageTemplateEdit

    /** The template becomes the default by moving to the first position. */
    data class MakeDefault(val index: Int) : MessageTemplateEdit

    /** The template at [from] moves to [to]; position 0 is the default. */
    data class Move(val from: Int, val to: Int) : MessageTemplateEdit
}

/**
 * Applies a [MessageTemplateEdit] to the templates: at most [MessageTemplate.MAX_TEMPLATES], at least one, name and
 * text cut to their length. What the rules do not allow changes nothing.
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

    /** Can the templates be saved like this (see [SaveMessageTemplatesUseCase])? */
    fun isValid(templates: List<MessageTemplate>): Boolean =
        templates.map { it.copy(name = it.name.trim(), text = it.text.trim()) }.isValidTemplateList()

    /** The prefilled template that "add template" opens; numbered after the existing ones. */
    fun newTemplate(templates: List<MessageTemplate>): MessageTemplate =
        MessageTemplate("Vorlage ${templates.size + 1}", "Hallo {Vorname}, ")

    private fun MessageTemplate.withinLimits() =
        copy(name = name.take(MessageTemplate.MAX_NAME_LENGTH), text = text.take(MessageTemplate.MAX_TEXT_LENGTH))
}
