package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.organization.data.InMemoryKeyValueStorage
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class KeyValueLanguagePreferenceRepositoryTest {
    @Test
    fun `follows the device without a stored or with an unknown choice`() {
        val storage = InMemoryKeyValueStorage()
        assertEquals(AppLanguage.SYSTEM, KeyValueLanguagePreferenceRepository(storage).language.value)

        storage.putString("app_language", "KLINGON")
        assertEquals(AppLanguage.SYSTEM, KeyValueLanguagePreferenceRepository(storage).language.value)
    }

    @Test
    fun `saved choice is emitted and restored by a new instance`() = runTest {
        val storage = InMemoryKeyValueStorage()

        KeyValueLanguagePreferenceRepository(storage).apply {
            save(AppLanguage.DUTCH)
            assertEquals(AppLanguage.DUTCH, language.value)
        }

        assertEquals(AppLanguage.DUTCH, KeyValueLanguagePreferenceRepository(storage).language.value)
    }
}
