package de.geosphere.congregationplaner.user.domain.repository

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import kotlinx.coroutines.flow.Flow

/** A member's own WhatsApp templates (`…/members/{uid}/settings/messageTemplates`). */
interface MessageTemplateRepository {
    /** Observes the stored templates; an empty list while none are stored. */
    fun observeTemplates(congregation: CongregationRef, uid: String): Flow<List<MessageTemplate>>

    /** Replaces the stored templates. */
    suspend fun saveTemplates(
        congregation: CongregationRef,
        uid: String,
        templates: List<MessageTemplate>,
    ): Result<Unit>
}
