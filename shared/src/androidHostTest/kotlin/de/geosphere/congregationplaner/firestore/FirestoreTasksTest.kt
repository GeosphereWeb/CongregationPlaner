package de.geosphere.congregationplaner.firestore

import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class FirestoreTasksTest {
    @Test
    fun awaitResultFailsWhenTheServerDoesNotAnswer() = runTest {
        // Offline, Firestore queues a write and never completes its task until the device is online again.
        val pending = mockk<Task<Void>>()
        every { pending.addOnSuccessListener(any<OnSuccessListener<Void>>()) } returns pending
        every { pending.addOnFailureListener(any()) } returns pending

        val exception = assertFailsWith<FirestoreUnavailableException> { pending.awaitResult() }
        assertTrue(exception.message.orEmpty().startsWith("Keine Verbindung zum Server."))
    }

    @Test
    fun awaitResultReturnsTheValueOfACompletedTask() = runTest {
        val success = slot<OnSuccessListener<String>>()
        val task = mockk<Task<String>>()
        every { task.addOnSuccessListener(capture(success)) } answers {
            success.captured.onSuccess("done")
            task
        }
        every { task.addOnFailureListener(any<OnFailureListener>()) } returns task

        assertEquals("done", task.awaitResult())
    }

    @Test
    fun awaitResultPassesOnTheFailureOfATask() = runTest {
        val failure = slot<OnFailureListener>()
        val task = mockk<Task<String>>()
        every { task.addOnSuccessListener(any<OnSuccessListener<String>>()) } returns task
        every { task.addOnFailureListener(capture(failure)) } answers {
            failure.captured.onFailure(IllegalStateException("denied"))
            task
        }

        assertFailsWith<IllegalStateException> { task.awaitResult() }
    }
}
