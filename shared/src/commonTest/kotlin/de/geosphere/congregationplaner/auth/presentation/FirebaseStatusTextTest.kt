package de.geosphere.congregationplaner.auth.presentation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.login_firebase_init
import congregationplaner.shared.generated.resources.login_firebase_missing
import congregationplaner.shared.generated.resources.login_offline
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FirebaseStatusTextTest {
    @Test
    fun `the status names start and missing configuration and missing connection and availability`() {
        assertEquals(Res.string.login_firebase_init, firebaseStatusText(ready = null, online = false))
        assertEquals(Res.string.login_firebase_missing, firebaseStatusText(ready = false, online = true))
        assertEquals(Res.string.login_offline, firebaseStatusText(ready = true, online = false))
        assertNull(firebaseStatusText(ready = true, online = true))
    }
}
