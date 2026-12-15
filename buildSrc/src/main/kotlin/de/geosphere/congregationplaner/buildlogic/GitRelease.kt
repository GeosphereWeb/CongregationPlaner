package de.geosphere.congregationplaner.buildlogic

import org.gradle.api.Project

private const val VERSION_KEY = "cp.releaseVersion"

/** Runs git in the root project; null when git is missing or fails (e.g. no repository). */
private fun Project.git(vararg args: String): String? = try {
    val exec = providers.exec {
        commandLine("git", *args)
        workingDir = rootDir
        isIgnoreExitValue = true
    }
    if (exec.result.get().exitValue == 0) exec.standardOutput.asText.get().trim() else null
} catch (expected: Exception) {
    null
}

/** Version of this checkout from the newest release tag (see ADR-0048); computed once per build. */
fun Project.releaseVersion(): ReleaseVersion {
    val extra = rootProject.extensions.extraProperties
    if (!extra.has(VERSION_KEY)) {
        val describe = withWorkingTree(
            git("describe", "--tags", "--match", "v[0-9]*", "--long", "--dirty"),
            git("status", "--porcelain", "--untracked-files=normal"),
        )
        extra.set(VERSION_KEY, ReleaseVersion.fromDescribe(describe))
    }
    return extra.get(VERSION_KEY) as ReleaseVersion
}

/** Release tags reachable from HEAD with the note files each contains, encoded for task inputs. */
fun Project.encodedTagSnapshots(): List<String> {
    val refs = git("for-each-ref", "--merged", "HEAD", "--format=%(refname:short)|%(creatordate:short)", "refs/tags/v*")
    return refs.orEmpty().lines().filter { it.isNotBlank() }.mapNotNull { line ->
        val (tag, date) = line.split('|')
        if (parseTag(tag) == null) return@mapNotNull null
        val files = git("ls-tree", "--name-only", tag, "release-notes/").orEmpty()
            .lines().map { it.substringAfterLast('/') }.filter { it.endsWith(".md") }
        encodeTag(TagSnapshot(tag.removePrefix("v"), date, files.toSet()))
    }
}

fun encodeTag(tag: TagSnapshot): String = "${tag.version}|${tag.date}|${tag.noteFiles.sorted().joinToString(",")}"

fun decodeTag(value: String): TagSnapshot {
    val (version, date, files) = value.split('|')
    return TagSnapshot(version, date, files.split(',').filter { it.isNotEmpty() }.toSet())
}
