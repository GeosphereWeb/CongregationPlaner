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
 * Real Firestore listeners for the desktop app via the JVM port of the Android SDK (`firebase-java-sdk`, CP-217, trial
 * balloon for variant C from CP-214). The sign-in still runs via REST; the SDK additionally signs in with the same
 * credentials so that the rules apply to the listeners. Reading via REST with cache remains the fallback:
 * `FIREBASE_LIVE_LISTENERS=false` switches the listeners off.
 */
internal object DesktopLiveFirestore : DesktopLiveSource {
    val enabled: Boolean by lazy {
        DesktopEnv.getValue("FIREBASE_LIVE_LISTENERS", "firebase.liveListeners")?.trim()?.lowercase() != "false"
    }

    private val app: FirebaseApp by lazy {
        // shortcut: the SDK's sign-in lives only in memory, like the REST sign-in of the desktop app; for "stay signed
        // in" use a
        // file in the user folder.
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
            // Firestore and Auth do not check the app ID; the SDK only requires one in a valid format.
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
        // The sign-in must be in place before the first listener, otherwise the listeners read without a token.
        auth
        FirebaseFirestore.getInstance(app).apply {
            if (desktopFirestoreUsesEmulator()) {
                val (host, port) = firestoreEmulatorHost().split(':')
                useEmulator(host, port.toInt())
            }
            // The desktop app needs no offline storage; without it nothing lies in the temp folder.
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

    // whereNotEqualTo(null) is the filter IS_NOT_NULL in the SDK, as the REST query and the rules expect.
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

    /** Signs the SDK in; an error does not abort the REST sign-in, the listeners then report "no rights". */
    fun signIn(email: String, password: String) {
        if (!enabled) return
        signedIn = true
        runCatching { Tasks.await(auth.signInWithEmailAndPassword(email, password), TIMEOUT_SECONDS, TimeUnit.SECONDS) }
            .onFailure { System.err.println("Live Firestore sign-in failed: ${it.message}") }
    }

    /** Does not start the SDK just to sign out if it was never signed in. */
    fun signOut() {
        if (signedIn) auth.signOut()
        signedIn = false
    }

    @Volatile
    private var signedIn = false
}

/** The documents of [query] live, in REST format, so that the existing readers apply. */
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
