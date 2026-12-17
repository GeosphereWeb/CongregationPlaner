package de.geosphere.congregationplaner.firestore

import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration.Companion.seconds

private const val FIRESTORE_LOG_TAG = "FirebaseFirestore"

internal fun logFirestoreFailure(operation: String, exception: Throwable) {
    Log.e(FIRESTORE_LOG_TAG, "Failed to $operation.", exception)
}

/** The server did not answer in time; offline writes stay queued and Firestore sends them once online again. */
internal class FirestoreUnavailableException(cause: Throwable) :
    Exception("Keine Verbindung zum Server. Änderungen werden übertragen, sobald du wieder online bist.", cause)

// Offline, Firestore completes a write task only once the server confirms it, which can take forever.
private val SERVER_ANSWER_TIMEOUT = 5.seconds

internal suspend fun <T> Task<T>.awaitResult(): T = try {
    withTimeout(SERVER_ANSWER_TIMEOUT) { awaitTask() }
} catch (exception: TimeoutCancellationException) {
    throw FirestoreUnavailableException(exception)
}

private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { continuation ->
    addOnSuccessListener { value ->
        if (continuation.isActive) continuation.resume(value)
    }
    addOnFailureListener { exception ->
        if (continuation.isActive) continuation.resumeWithException(exception)
    }
}

/**
 * Führt [block] aus und bildet Fehler (außer Abbruch) auf [Result.failure] ab. Fehler, für die
 * [isExpected] zutrifft, sind fachliche Ergebnisse und werden nicht geloggt.
 */
internal suspend fun <T> runFirestoreCatching(
    operation: String,
    isExpected: (Exception) -> Boolean = { false },
    block: suspend () -> T,
): Result<T> = try {
    Result.success(block())
} catch (exception: CancellationException) {
    throw exception
} catch (exception: DemoModeException) {
    // Demo mode refuses writes on purpose; that is no Firestore failure worth logging.
    Result.failure(exception)
} catch (exception: Exception) {
    if (!isExpected(exception)) logFirestoreFailure(operation, exception)
    Result.failure(exception)
}

/** Like [runFirestoreCatching], but for writes: in demo mode it fails before [block] reaches the SDK. */
internal suspend fun <T> runFirestoreWrite(
    operation: String,
    isExpected: (Exception) -> Boolean = { false },
    block: suspend () -> T,
): Result<T> = runFirestoreCatching(operation, isExpected) {
    DemoModeGate.checkWritable()
    block()
}

/** Beobachtet alle Dokumente von [query] und bildet sie mit [toDomain] ab; Fehler beenden den Flow. */
internal fun <T> observeDocuments(query: Query, entity: String, toDomain: (DocumentSnapshot) -> T): Flow<List<T>> =
    callbackFlow {
        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                logFirestoreFailure("observe ${entity}s", error)
                close(error)
                return@addSnapshotListener
            }
            if (snapshot == null) {
                val exception = IllegalStateException("Firestore returned an empty $entity snapshot.")
                logFirestoreFailure("observe ${entity}s", exception)
                close(exception)
                return@addSnapshotListener
            }
            runCatching { snapshot.documents.map(toDomain) }
                .onSuccess { trySend(it) }
                .onFailure {
                    logFirestoreFailure("parse $entity snapshot", it)
                    close(it)
                }
        }
        awaitClose { registration.remove() }
    }

internal fun DocumentSnapshot.stringField(name: String): String = when (val value = get(name)) {
    null -> ""
    is String -> value
    else -> throw IllegalArgumentException("Firestore field '$name' must be a string.")
}
