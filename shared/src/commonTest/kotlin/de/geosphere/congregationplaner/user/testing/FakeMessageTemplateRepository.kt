package de.geosphere.congregationplaner.user.testing

import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import de.geosphere.congregationplaner.user.domain.repository.MessageTemplateRepository
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory [MessageTemplateRepository]; [saveResult] sets an error when saving, [suspendSaves] makes saving hang (to
 * check the state meanwhile).
 */
internal class FakeMessageTemplateRepository(templates: List<MessageTemplate> = emptyList()) :
    MessageTemplateRepository {
    val templates = MutableStateFlow(templates)
    var saveResult: Result<Unit> = Result.success(Unit)
    val saved = mutableListOf<Pair<String, List<MessageTemplate>>>()
    var suspendSaves = false
    var saveCalls = 0

    override fun observeTemplates(congregation: CongregationRef, uid: String): Flow<List<MessageTemplate>> = templates

    override suspend fun saveTemplates(
        congregation: CongregationRef,
        uid: String,
        templates: List<MessageTemplate>,
    ): Result<Unit> {
        saveCalls++
        if (suspendSaves) awaitCancellation()
        return saveResult.onSuccess {
            saved += uid to templates
            this.templates.value = templates
        }
    }
}
