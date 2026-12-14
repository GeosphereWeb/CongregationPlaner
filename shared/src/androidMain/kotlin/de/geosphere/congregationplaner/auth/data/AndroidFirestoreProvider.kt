package de.geosphere.congregationplaner.auth.data

import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MemoryCacheSettings

/**
 * Liefert die gemeinsame Firestore-Instanz. Der Emulator darf pro Instanz nur einmal und vor dem
 * ersten Zugriff konfiguriert werden, daher wird die Instanz hier zentral und einmalig erzeugt.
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
     * Nur ein Speicher-Cache wie beim Desktop: Nach dem Abmelden bleiben keine Versammlungsdaten auf dem Gerät, und
     * Backup oder Geräteübertragung finden keine (CP-245).
     */
    internal fun firestoreSettings(): FirebaseFirestoreSettings = FirebaseFirestoreSettings.Builder()
        .setLocalCacheSettings(MemoryCacheSettings.newBuilder().build())
        .build()

    private const val FIRESTORE_EMULATOR_PORT = 8080
}
