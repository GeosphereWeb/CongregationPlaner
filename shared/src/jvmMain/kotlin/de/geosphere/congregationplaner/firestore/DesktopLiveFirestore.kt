package de.geosphere.congregationplaner.firestore

import android.app.Application
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebasePlatform
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldPath
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import de.geosphere.congregationplaner.auth.data.DesktopEnv
import de.geosphere.congregationplaner.auth.data.desktopAuthEmulatorUrl
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Echte Firestore-Listener für die Desktop-App über den JVM-Nachbau des Android-SDK (`firebase-java-sdk`, CP-217,
 * Testballon zu Variante C aus CP-214). Die Anmeldung läuft weiter über REST; das SDK meldet sich mit denselben
 * Zugangsdaten zusätzlich an, damit die Rules für die Listener gelten. Lesen über REST mit Zwischenspeicher bleibt
 * der Rückfallweg: `FIREBASE_LIVE_LISTENERS=false` schaltet die Listener ab.
 */
internal object DesktopLiveFirestore : DesktopLiveSource {
    val enabled: Boolean by lazy {
        DesktopEnv.getValue("FIREBASE_LIVE_LISTENERS", "firebase.liveListeners")?.trim()?.lowercase() != "false"
    }

    private val app: FirebaseApp by lazy {
        // shortcut: die Anmeldung des SDK liegt nur im Speicher, wie die REST-Anmeldung der Desktop-App; für
        // „angemeldet bleiben“ eine Datei im Nutzerordner verwenden.
        FirebasePlatform.initializeFirebasePlatform(object : FirebasePlatform() {
            val storage = ConcurrentHashMap<String, String>()
            override fun store(key: String, value: String) = storage.set(key, value)
            override fun retrieve(key: String) = storage[key]
            override fun clear(key: String) {
                storage.remove(key)
            }
            override fun log(msg: String) = println("firebase: $msg")
        })
        val options = FirebaseOptions.Builder()
            .setProjectId(checkNotNull(DesktopEnv.getValue("FIREBASE_PROJECT_ID", "firebase.projectId")))
            .setApiKey(checkNotNull(DesktopEnv.getValue("FIREBASE_WEB_API_KEY", "firebase.webApiKey")))
            // Firestore und Auth prüfen die App-ID nicht; das SDK verlangt nur eine im gültigen Format.
            .setApplicationId(PLACEHOLDER_APP_ID)
            .build()
        FirebaseApp.initializeApp(Application(), options)
    }

    private val auth: FirebaseAuth by lazy {
        FirebaseAuth.getInstance(app).apply {
            desktopAuthEmulatorUrl()?.let { URI(it) }?.let { useEmulator(it.host, it.port) }
        }
    }

    val firestore: FirebaseFirestore by lazy {
        // Die Anmeldung muss vor dem ersten Listener stehen, sonst lesen die Listener ohne Token.
        auth
        FirebaseFirestore.getInstance(app).apply {
            if (desktopFirestoreUsesEmulator()) {
                val (host, port) = firestoreEmulatorHost().split(':')
                useEmulator(host, port.toInt())
            }
            // Offline-Speicher braucht die Desktop-App nicht; ohne ihn liegt nichts im Temp-Ordner.
            firestoreSettings = FirebaseFirestoreSettings.Builder().setPersistenceEnabled(false).build()
        }
    }

    override fun collection(path: String, idRange: ClosedRange<String>?): Flow<List<FirestoreRestDocument>> {
        val all: Query = firestore.collection(path)
        val query = idRange?.let {
            all.whereGreaterThanOrEqualTo(FieldPath.documentId(), it.start)
                .whereLessThanOrEqualTo(FieldPath.documentId(), it.endInclusive)
        } ?: all
        return liveDocuments(query)
    }

    override fun arrayContainsAny(
        path: String,
        field: String,
        values: List<String>,
    ): Flow<List<FirestoreRestDocument>> =
        liveDocuments(firestore.collection(path).whereArrayContainsAny(field, values))

    override fun equalTo(path: String, field: String, value: String): Flow<List<FirestoreRestDocument>> =
        liveDocuments(firestore.collection(path).whereEqualTo(field, value))

    // whereNotEqualTo(null) ist im SDK der Filter IS_NOT_NULL, wie die REST-Abfrage und die Rules ihn erwarten.
    override fun notNull(path: String, field: String): Flow<List<FirestoreRestDocument>> =
        liveDocuments(firestore.collection(path).whereNotEqualTo(field, null))

    override fun document(path: String, id: String): Flow<FirestoreRestDocument?> = callbackFlow {
        val registration = firestore.collection(path).document(id).addSnapshotListener { snapshot, error ->
            if (error != null) {
                close(error)
            } else if (snapshot != null) {
                trySend(
                    snapshot.takeIf {
                        it.exists()
                    }?.let { FirestoreRestDocument(it.id, restFields(it.data.orEmpty())) },
                )
            }
        }
        awaitClose { registration.remove() }
    }

    // Metadata changes are included because the server may only confirm what the empty cache already claimed.
    override fun confirmedDocument(path: String, id: String): Flow<FirestoreRestDocument?> = callbackFlow {
        val document = firestore.collection(path).document(id)
        val registration = document.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            when {
                error != null -> close(error)
                snapshot == null -> Unit
                snapshot.exists() -> trySend(FirestoreRestDocument(snapshot.id, restFields(snapshot.data.orEmpty())))
                !snapshot.metadata.isFromCache -> trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    /** Meldet das SDK an; ein Fehler bricht die REST-Anmeldung nicht ab, die Listener melden dann „keine Rechte“. */
    fun signIn(email: String, password: String) {
        if (!enabled) return
        signedIn = true
        runCatching { Tasks.await(auth.signInWithEmailAndPassword(email, password), TIMEOUT_SECONDS, TimeUnit.SECONDS) }
            .onFailure { System.err.println("Live Firestore sign-in failed: ${it.message}") }
    }

    /** Startet das SDK nicht erst zum Abmelden, wenn es nie angemeldet war. */
    fun signOut() {
        if (signedIn) auth.signOut()
        signedIn = false
    }

    @Volatile
    private var signedIn = false
}

/** Die Dokumente von [query] live, im REST-Format, damit die vorhandenen Leser gelten. */
internal fun liveDocuments(query: Query): Flow<List<FirestoreRestDocument>> = callbackFlow {
    val registration = query.addSnapshotListener { snapshot, error ->
        if (error != null) {
            close(error)
        } else if (snapshot != null) {
            trySend(snapshot.documents.map { FirestoreRestDocument(it.id, restFields(it.data.orEmpty())) })
        }
    }
    awaitClose { registration.remove() }
}

private const val PLACEHOLDER_APP_ID = "1:000000000000:android:0000000000000000"
private const val TIMEOUT_SECONDS = 20L
