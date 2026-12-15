package de.geosphere.congregationplaner.buildlogic

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ReleaseNotesTest {
    private fun note(file: String, kind: NoteKind = NoteKind.NEW) = Note(file, kind, "Text $file")

    @Test
    fun parseNoteHandlesWindowsLineEndingsAndBom() {
        val note = parseNote("CP-241.md", "﻿Neu\r\nGlobale Admins pausieren Vorträge.\r\n\r\n")
        assertEquals(Note("CP-241.md", NoteKind.NEW, "Globale Admins pausieren Vorträge."), note)
    }

    @Test
    fun parseNoteJoinsTextLinesWithASpace() {
        val note = parseNote("CP-7-2.md", "Behoben\nErste Zeile\n  zweite Zeile\n")
        assertEquals(Note("CP-7-2.md", NoteKind.FIXED, "Erste Zeile zweite Zeile"), note)
    }

    @Test
    fun parseNoteRejectsAnUnknownKindWithTheFileName() {
        val error = assertFailsWith<IllegalArgumentException> { parseNote("CP-241.md", "Feature\nx") }
        assertTrue("CP-241.md" in error.message.orEmpty(), error.message)
    }

    @Test
    fun parseNoteRejectsWrongNamesAndBadTexts() {
        assertFailsWith<IllegalArgumentException> { parseNote("notes.md", "Neu\nx") }
        assertFailsWith<IllegalArgumentException> { parseNote("CP-1.md", "Neu\n") }
        assertFailsWith<IllegalArgumentException> { parseNote("CP-1.md", "Neu\n" + "a".repeat(301)) }
        assertEquals(300, parseNote("CP-1.md", "Neu\n" + "a".repeat(300)).text.length)
    }

    @Test
    fun assignNotesPutsEachNoteIntoTheFirstReleaseContainingIt() {
        val tags = listOf(
            TagSnapshot("1.2.0", "2026-12-20", setOf("CP-1.md", "CP-2.md")),
            TagSnapshot("1.1.0", "2026-12-16", setOf("CP-1.md")),
            TagSnapshot("1.3.0", "2026-12-24", setOf("CP-1.md", "CP-2.md")),
        )
        val releases = assignNotes(tags, listOf(note("CP-1.md"), note("CP-2.md"), note("CP-3.md")))
        assertEquals(listOf("unreleased", "1.3.0", "1.2.0", "1.1.0"), releases.map { it.version })
        assertEquals(listOf(null, "2026-12-24", "2026-12-20", "2026-12-16"), releases.map { it.date })
        assertEquals(
            listOf(listOf("CP-3.md"), emptyList(), listOf("CP-2.md"), listOf("CP-1.md")),
            releases.map { release -> release.notes.map { it.file } },
        )
    }

    @Test
    fun assignNotesSortsNewBeforeFixedThenByFile() {
        val notes = listOf(note("CP-9.md", NoteKind.FIXED), note("CP-3.md"), note("CP-10.md"))
        val releases = assignNotes(emptyList(), notes)
        assertEquals(listOf("CP-10.md", "CP-3.md", "CP-9.md"), releases.single().notes.map { it.file })
    }

    @Test
    fun noUnreleasedEntryWhenEveryNoteIsTagged() {
        val releases = assignNotes(listOf(TagSnapshot("1.1.0", "2026-12-16", setOf("CP-1.md"))), listOf(note("CP-1.md")))
        assertEquals(listOf("1.1.0"), releases.map { it.version })
    }

    @Test
    fun renderMarkdownNamesEmptyAndUnreleasedReleases() {
        val markdown = renderMarkdown(
            listOf(
                NoteRelease("unreleased", null, listOf(Note("CP-3.md", NoteKind.FIXED, "Absturz behoben."))),
                NoteRelease("1.1.0", "2026-12-16", emptyList()),
            ),
        )
        assertTrue("## Noch nicht veröffentlicht" in markdown, markdown)
        assertTrue("### Behoben\n\n- Absturz behoben." in markdown, markdown)
        assertTrue("## Version 1.1.0 (16.12.2026)\n\nNur interne Verbesserungen." in markdown, markdown)
    }

    @Test
    fun renderKotlinEscapesQuotesAndDollarSigns() {
        val code = renderKotlin(
            "1.1.0",
            false,
            listOf(NoteRelease("1.1.0", "2026-12-16", listOf(Note("CP-1.md", NoteKind.NEW, "Sag \"Hallo\" für \$5 \\ ok")))),
        )
        assertTrue("const val VERSION: String = \"1.1.0\"" in code, code)
        assertTrue("const val IS_DEV: Boolean = false" in code, code)
        assertTrue("ReleaseNote(ReleaseNoteKind.NEW, \"Sag \\\"Hallo\\\" für \\\$5 \\\\ ok\")" in code, code)
        assertTrue("AppRelease(\n            \"1.1.0\",\n            \"2026-12-16\"," in code, code)
    }

    @Test
    fun renderKotlinWritesNullForUnreleased() {
        val code = renderKotlin("1.1.1-dev", true, listOf(NoteRelease("unreleased", null, emptyList())))
        assertTrue("\"unreleased\",\n            null," in code, code)
    }

    @Test
    fun tagSnapshotsSurviveEncoding() {
        val tag = TagSnapshot("1.2.0", "2026-12-20", setOf("CP-2.md", "CP-1.md"))
        assertEquals("1.2.0|2026-12-20|CP-1.md,CP-2.md", encodeTag(tag))
        assertEquals(tag, decodeTag(encodeTag(tag)))
        assertEquals(TagSnapshot("1.1.0", "2026-12-16", emptySet()), decodeTag("1.1.0|2026-12-16|"))
    }
}
