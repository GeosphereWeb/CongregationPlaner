package de.geosphere.congregationplaner.firestore

import java.io.File
import kotlin.test.Test
import kotlin.test.assertTrue

/** Every Firestore write in androidMain must pass the demo mode gate before it reaches the SDK. */
class AndroidWriteSitesTest {
    private val writeCall = Regex("""\.(set|update|add)\(|\.delete\(\)|\.commit\(\)|runTransaction""")

    // A write is guarded when the nearest enclosing Firestore block above it is runFirestoreWrite, or when
    // checkWritable() is called between that block's start and the write.
    @Test
    fun `every firestore write passes the demo mode gate`() {
        val unguarded = sourceFiles().flatMap { file ->
            val lines = file.readLines()
            lines.indices.filter { index -> isWrite(lines[index]) && !isGuarded(lines, index) }
                .map { "${file.name}:${it + 1}: ${lines[it].trim()}" }
        }

        assertTrue(unguarded.isEmpty(), "Unguarded Firestore writes:\n" + unguarded.joinToString("\n"))
    }

    private fun sourceFiles(): List<File> = File("src/androidMain/kotlin").walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .filter { file -> file.readText().contains("com.google.firebase.firestore") }
        .toList()
        .also { assertTrue(it.isNotEmpty(), "No androidMain sources found from ${File(".").absolutePath}") }

    private fun isWrite(line: String): Boolean =
        writeCall.containsMatchIn(line) && !line.contains("FieldValue.delete()") && !line.trimStart().startsWith("//")

    private fun isGuarded(lines: List<String>, index: Int): Boolean {
        for (above in index downTo 0) {
            val line = lines[above]
            if (line.contains("checkWritable()") || line.contains("runFirestoreWrite(")) return true
            if (line.contains("runFirestoreCatching(")) return false
        }
        return false
    }
}
