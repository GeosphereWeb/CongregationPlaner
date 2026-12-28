package de.geosphere.congregationplaner.firestore

/** The server did not answer in time; offline writes stay queued and Firestore sends them once online again. */
internal class FirestoreUnavailableException(cause: Throwable) :
    Exception("Keine Verbindung zum Server. Änderungen werden übertragen, sobald du wieder online bist.", cause)
