package de.geosphere.congregationplaner.importer.data

import de.geosphere.congregationplaner.importer.data.XmlEvent.End
import de.geosphere.congregationplaner.importer.data.XmlEvent.Start
import de.geosphere.congregationplaner.importer.data.XmlEvent.Text
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.measureTime

class XmlEventsTest {
    private fun events(xml: String) = xmlEvents(xml).toList()

    @Test
    fun longAttributeNameParsesInLinearTime() {
        val xml = "<a " + "x".repeat(100_000) + "/>"

        val duration = measureTime { runCatching { events(xml) } }

        assertTrue(duration < 2.seconds, "Parsing took $duration")
    }

    @Test
    fun attributeWithoutValueIsRejected() {
        assertFailsWith<IllegalStateException> { events("<a b/>") }
        assertFailsWith<IllegalStateException> { events("<a b=1/>") }
        assertFailsWith<IllegalStateException> { events("<a b=\"1/>") }
    }

    @Test
    fun cellAttributesKeepAllValues() {
        assertEquals(
            listOf(Start("c", mapOf("r" to "A1", "s" to "1", "t" to "")), End("c")),
            events("""<c r="A1" s='1' t=""/>"""),
        )
        assertEquals(
            listOf(Start("c", mapOf("r" to "B2", "t" to "s")), End("c")),
            events("""<c r = "B2"t="s" />"""),
        )
    }

    @Test
    fun elementsAttributesAndTextUseLocalNames() {
        val xml = """<?xml version="1.0"?><x:a x:id="1" b='zwei'><c/>Text</x:a>"""

        val expected = listOf(
            Start("a", mapOf("id" to "1", "b" to "zwei")),
            Start("c", emptyMap()),
            End("c"),
            Text("Text"),
            End("a"),
        )
        assertEquals(expected, events(xml))
    }

    @Test
    fun decodesPredefinedAndNumericEntities() {
        val text = events("<t>&amp;&lt;&gt;&quot;&apos;&#228;&#xFC;&#x1F600;</t>")[1]

        assertEquals(Text("&<>\"'äü😀"), text)
    }

    @Test
    fun cdataIsTextAndCommentsAreSkipped() {
        assertEquals(
            listOf(Start("t", emptyMap()), Text("<roh> & ok"), End("t")),
            events("<t><!-- egal --><![CDATA[<roh> & ok]]></t>"),
        )
    }

    @Test
    fun aGreaterThanInsideAnAttributeDoesNotEndTheTag() {
        assertEquals(Start("a", mapOf("f" to "x>y")), events("""<a f="x>y"></a>""").first())
    }

    @Test
    fun rejectsDtdsAndUnclosedTags() {
        assertFailsWith<IllegalStateException> { events("<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///\">]><x/>") }
        assertFailsWith<IllegalStateException> { events("<a b=\"1\"") }
    }
}
