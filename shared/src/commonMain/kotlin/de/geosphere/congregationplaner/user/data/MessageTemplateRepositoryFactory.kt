package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.repository.MessageTemplateRepository

expect fun createMessageTemplateRepository(): MessageTemplateRepository

/** The settings document with the templates; the rules allow only this one below `settings`. */
internal const val MESSAGE_TEMPLATES_DOCUMENT_ID = "messageTemplates"

internal fun CongregationRef.memberSettingsPath(uid: String): String = "$membersPath/$uid/settings"
