package de.geosphere.congregationplaner.firestore

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A write was refused because the signed-in member is in demo mode; the message is shown to the user as is. */
class DemoModeException : IllegalStateException("Demomodus: Änderungen werden nicht gespeichert.")

/**
 * Process-wide switch for demo mode (ADR-0051): while active, every Firestore write fails with [DemoModeException]
 * before it reaches the SDK or the REST API. The user access state switches it with the signed-in member.
 */
object DemoModeGate {
    private val mutableActive = MutableStateFlow(false)
    val active: StateFlow<Boolean> = mutableActive.asStateFlow()

    fun set(active: Boolean) {
        mutableActive.value = active
    }

    fun checkWritable() {
        if (mutableActive.value) throw DemoModeException()
    }
}
