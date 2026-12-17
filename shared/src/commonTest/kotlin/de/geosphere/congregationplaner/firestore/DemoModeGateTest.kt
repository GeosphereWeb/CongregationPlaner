package de.geosphere.congregationplaner.firestore

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class DemoModeGateTest {
    @AfterTest
    fun reset() = DemoModeGate.set(false)

    @Test
    fun `checkWritable throws only while demo mode is active`() {
        DemoModeGate.checkWritable()

        DemoModeGate.set(true)
        val error = assertFailsWith<DemoModeException> { DemoModeGate.checkWritable() }
        assertEquals("Demomodus: Änderungen werden nicht gespeichert.", error.message)

        DemoModeGate.set(false)
        DemoModeGate.checkWritable()
    }
}
