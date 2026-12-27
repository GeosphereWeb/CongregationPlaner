package de.geosphere.congregationplaner.talk.presentation.requests

import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import de.geosphere.congregationplaner.talk.domain.model.RequestFilter
import de.geosphere.congregationplaner.talk.presentation.common.inlineTextRes
import de.geosphere.congregationplaner.talk.presentation.common.textRes
import kotlin.test.Test
import kotlin.test.assertEquals

class RequestLabelsTest {
    @Test
    fun `every entry has a text of its own`() {
        assertEquals(RequestFilter.entries.size, RequestFilter.entries.map { it.textRes }.toSet().size)
        assertEquals(ContactKind.entries.size, ContactKind.entries.map { it.textRes }.toSet().size)
        assertEquals(ContactResult.entries.size, ContactResult.entries.map { it.textRes }.toSet().size)
        assertEquals(ContactResult.entries.size, ContactResult.entries.map { it.inlineTextRes }.toSet().size)
    }
}
