package de.geosphere.congregationplaner.talk.presentation.picker

import de.geosphere.congregationplaner.talk.domain.model.ExternalSpeaker
import de.geosphere.congregationplaner.talk.presentation.directory.DirectoryFilter
import de.geosphere.congregationplaner.talk.presentation.directory.congregationOptions
import kotlin.test.Test
import kotlin.test.assertEquals

class SpeakerPickerFilterTest {
    private fun speaker(id: String, firstName: String, congregation: String, circuit: String) = ExternalSpeaker(
        id,
        "Redner",
        firstName,
        congregation.substringBefore("@"),
        congregationId = congregation,
        circuitId = circuit,
        circuitName = "Kreis $circuit",
    )

    private val tim = speaker("1", "Tim", "Nord@c1", "c1")
    private val eva = speaker("2", "Eva", "Süd@c1", "c1")
    private val tom = speaker("3", "Tom", "Nord@c2", "c2")
    private val tina = speaker("4", "Tina", "Nord@c1", "c1")
    private val unknown = ExternalSpeaker("5", "Alt", "Ali", "Irgendwo")
    private val speakers = listOf(tim, eva, tom, tina, unknown)

    @Test
    fun `inactive filter keeps every speaker`() {
        assertEquals(speakers, speakers.inFilter(DirectoryFilter()))
    }

    @Test
    fun `congregation filter keeps only its speakers`() {
        assertEquals(listOf(tim, tina), speakers.inFilter(DirectoryFilter(congregationIds = setOf("Nord@c1"))))
    }

    @Test
    fun `circuit filter keeps speakers of all its congregations`() {
        assertEquals(listOf(tim, eva, tina), speakers.inFilter(DirectoryFilter(circuitIds = setOf("c1"))))
    }

    @Test
    fun `active filter drops speakers without congregation`() {
        assertEquals(listOf(tom), speakers.inFilter(DirectoryFilter(circuitIds = setOf("c2"))))
    }

    @Test
    fun `same congregation name in two circuits stays two options`() {
        val directory = listOf(tim, tom).pickerDirectory()

        assertEquals(2, directory.congregations.size)
        assertEquals(
            listOf("Nord (Kreis c1)", "Nord (Kreis c2)"),
            directory.congregationOptions(DirectoryFilter(), "").map { it.label },
        )
    }

    @Test
    fun `picker directory lists circuits and congregations of the speakers once by name`() {
        val directory = speakers.pickerDirectory()

        assertEquals(listOf("Kreis c1", "Kreis c2"), directory.circuits.map { it.name })
        assertEquals(listOf("Nord@c1", "Nord@c2", "Süd@c1"), directory.congregations.map { it.id })
        assertEquals(emptyList(), directory.speakers)
    }

    @Test
    fun `search and filter apply together`() {
        val filter = DirectoryFilter(congregationIds = setOf("Nord@c1"))

        assertEquals(listOf(tim), speakers.pickerExternal("tim", filter))
    }

    @Test
    fun `search outside the chosen place finds nothing`() {
        val northOfCircuit1 = DirectoryFilter(congregationIds = setOf("Nord@c1"))
        val circuit1 = DirectoryFilter(circuitIds = setOf("c1"))

        assertEquals(emptyList<ExternalSpeaker>(), speakers.pickerExternal("eva", northOfCircuit1))
        assertEquals(emptyList<ExternalSpeaker>(), speakers.pickerExternal("tom", circuit1))
    }
}
