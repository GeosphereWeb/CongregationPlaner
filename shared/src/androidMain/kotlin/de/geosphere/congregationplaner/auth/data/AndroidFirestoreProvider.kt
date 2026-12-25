package de.geosphere.congregationplaner.auth.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings

/**
 * Provides the shared Firestore instance. The emulator may only be configured once per instance and before the
 * first access, so the instance is created here centrally and only once.
 */
internal object AndroidFirestoreProvider {
    val firestore: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance().also { firestore ->
            firestore.firestoreSettings = firestoreSettings()
            if (FirebaseAndroidContextHolder.useAuthEmulator) {
                firestore.useEmulator(FirebaseAndroidContextHolder.authEmulatorHost, FIRESTORE_EMULATOR_PORT)
            }
        }
    }

    /**
     * Only a memory cache as on the desktop: after signing out no congregation data stays on the device, and backup or
     * device transfer find none (CP-245).
     */
    internal fun firestoreSettings(): FirebaseFirestoreSettings = FirebaseFirestoreSettings.Builder()
        .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
        .build()

    private const val FIRESTORE_EMULATOR_PORT = 8080
}
