package de.geosphere.congregationplaner.testing

import android.util.Log
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.android.gms.tasks.Task
import io.mockk.every
import io.mockk.mockk
import io.mockk.mockkStatic
import io.mockk.unmockkStatic
import kotlin.test.assertEquals

/** Returns a task that serves its listeners immediately with [value]. */
internal inline fun <reified T> successTask(value: T): Task<T> {
    val task = mockk<Task<T>>()
    every { task.addOnSuccessListener(any<OnSuccessListener<in T>>()) } answers {
        firstArg<OnSuccessListener<in T>>().onSuccess(value)
        task
    }
    every { task.addOnFailureListener(any<OnFailureListener>()) } returns task
    return task
}

/** Returns a task that serves its failure listeners immediately with [exception]. */
internal inline fun <reified T> failedTask(exception: Exception): Task<T> {
    val task = mockk<Task<T>>()
    every { task.addOnSuccessListener(any<OnSuccessListener<in T>>()) } returns task
    every { task.addOnFailureListener(any<OnFailureListener>()) } answers {
        firstArg<OnFailureListener>().onFailure(exception)
        task
    }
    return task
}

/** Runs [block] with a mocked `android.util.Log` (not available in host tests). */
internal inline fun <T> withMockedLog(block: () -> T): T {
    mockkStatic(Log::class)
    every { Log.e(any(), any(), any<Throwable>()) } returns 0
    return try {
        block()
    } finally {
        unmockkStatic(Log::class)
    }
}

/**
 * Checks that [result] fails with an exception of the type and message of [expected].
 * Identity is deliberately not checked because coroutines may copy exceptions when passing them on.
 */
internal fun assertFailure(expected: Throwable, result: Result<*>) {
    val actual = result.exceptionOrNull()
    assertEquals(expected::class, actual?.let { it::class })
    assertEquals(expected.message, actual?.message)
}
