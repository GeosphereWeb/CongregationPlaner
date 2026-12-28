package de.geosphere.congregationplaner.firestore

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.demo_mode_refused
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.knownText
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
        assertEquals(UiText(Res.string.demo_mode_refused), error.knownText())

        DemoModeGate.set(false)
        DemoModeGate.checkWritable()
    }
}
