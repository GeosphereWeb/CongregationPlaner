package de.geosphere.congregationplaner.talk.presentation.reference

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.catalog_error_not_allowed
import congregationplaner.shared.generated.resources.catalog_error_number_taken
import congregationplaner.shared.generated.resources.catalog_save_talk_failed
import congregationplaner.shared.generated.resources.raw_text
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import kotlin.test.Test
import kotlin.test.assertEquals

class CatalogErrorTextsTest {
    private val fallback = Res.string.catalog_save_talk_failed

    @Test
    fun `domain errors are translated with their values`() {
        assertEquals(
            UiText(Res.string.catalog_error_number_taken, listOf(7)),
            TalkReferenceException.NumberTaken(7).catalogMessage(fallback),
        )
        assertEquals(
            UiText(Res.string.catalog_error_not_allowed),
            TalkReferenceException.NotAllowed().catalogMessage(fallback),
        )
        assertEquals(Talk.MAX_NUMBER, TalkReferenceException.InvalidTalk().uiText().args.first())
    }

    @Test
    fun `other failures keep their message or get the fallback`() {
        assertEquals(
            UiText(Res.string.raw_text, listOf("offline")),
            IllegalStateException("offline").catalogMessage(fallback),
        )
        assertEquals(UiText(fallback), IllegalStateException().catalogMessage(fallback))
    }
}
