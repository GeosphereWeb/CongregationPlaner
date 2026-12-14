package de.geosphere.congregationplaner.auth.data

import com.google.firebase.firestore.MemoryCacheSettings
import kotlin.test.Test
import kotlin.test.assertIs

class AndroidFirestoreProviderTest {
    @Test
    fun `firestore settings use a memory cache`() {
        assertIs<MemoryCacheSettings>(AndroidFirestoreProvider.firestoreSettings().cacheSettings)
    }
}
