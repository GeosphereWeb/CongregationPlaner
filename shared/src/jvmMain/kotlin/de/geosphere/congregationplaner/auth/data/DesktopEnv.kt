package de.geosphere.congregationplaner.auth.data

import java.io.File

internal object DesktopEnv {
    private val candidateFiles by lazy {
        val currentDir = File(System.getProperty("user.dir") ?: ".").absoluteFile
        envSearchRoots(currentDir).map { File(it, ".env") }
    }

    // Only markers of the project root: every Gradle module has its own build.gradle.kts.
    private val projectMarkers = listOf("settings.gradle.kts", "settings.gradle", ".git")

    /**
     * Die Ordner, deren `.env` gelesen wird: vom [start] aufwärts bis einschließlich der Projektwurzel (erster Ordner
     * mit Gradle-Settings oder `.git`). Ohne Projektwurzel nur [start], damit keine `.env` aus fremden
     * Elternordnern die Anmeldung umleiten kann (CP-244).
     */
    internal fun envSearchRoots(start: File): List<File> {
        val roots = mutableListOf<File>()
        var dir: File? = start
        while (dir != null) {
            val current = dir
            roots += current
            if (projectMarkers.any { File(current, it).exists() }) return roots
            dir = current.parentFile
        }
        return listOf(start)
    }

    fun load(): Map<String, String> {
        val values = linkedMapOf<String, String>()
        candidateFiles.forEach { file -> loadFile(file, values) }
        return values
    }

    internal fun loadFile(file: File, values: MutableMap<String, String>) {
        if (!file.isFile) return

        file.forEachLine { rawLine ->
            parseEntry(rawLine)?.let { (key, value) -> values.putIfAbsent(key, value) }
        }
    }

    internal fun parseEntry(rawLine: String): Pair<String, String>? {
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) return null

        val separator = line.indexOf('=')
        if (separator <= 0) return null

        val key = line.substring(0, separator).trim()
        if (key.isEmpty()) return null

        val value = line.substring(separator + 1).trim().removeSurrounding("\"").removeSurrounding("'")
        return key to value
    }

    /**
     * Der Schalter `FIREBASE_USE_EMULATOR` für Anmeldung und Firestore zugleich: `true` nutzt die lokalen Emulatoren,
     * `false` die Online-Datenbank, `null` (nicht gesetzt) lässt die einzelnen Emulator-Variablen entscheiden.
     */
    fun useEmulatorSetting(): Boolean? = parseUseEmulator(getValue("FIREBASE_USE_EMULATOR", "firebase.useEmulator"))

    internal fun parseUseEmulator(value: String?): Boolean? = when (value?.trim()?.lowercase()) {
        "true" -> true
        "false" -> false
        else -> null
    }

    fun getValue(vararg keys: String): String? {
        val environment = keys.mapNotNull { key -> System.getenv(key)?.let { key to it } }.toMap()
        val properties = keys.mapNotNull { key -> System.getProperty(key)?.let { key to it } }.toMap()
        return findValue(keys, environment, properties, load())
    }

    internal fun findValue(
        keys: Array<out String>,
        environment: Map<String, String>,
        properties: Map<String, String>,
        loaded: Map<String, String>,
    ): String? {
        keys.forEach { key ->
            environment[key]?.takeIf { it.isNotBlank() }?.let { return it }
            properties[key]?.takeIf { it.isNotBlank() }?.let { return it }
        }

        keys.forEach { key ->
            loaded[key]?.takeIf { it.isNotBlank() }?.let { return it }
            loaded[key.replace("_", ".")]?.takeIf { it.isNotBlank() }?.let { return it }
        }

        return null
    }
}
