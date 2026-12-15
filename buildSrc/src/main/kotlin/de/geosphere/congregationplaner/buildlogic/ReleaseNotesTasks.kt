package de.geosphere.congregationplaner.buildlogic

import org.gradle.api.DefaultTask
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction

/** Inputs shared by both tasks: the release tags and the note files of the working copy. */
abstract class ReleaseNotesTask : DefaultTask() {
    @get:Input
    abstract val tags: ListProperty<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.NAME_ONLY)
    abstract val noteFiles: ConfigurableFileCollection

    protected fun releases(): List<NoteRelease> {
        val notes = noteFiles.files.sortedBy { it.name }.map { parseNote(it.name, it.readText()) }
        return assignNotes(tags.get().map(::decodeTag), notes)
    }
}

/** Writes `AppReleaseInfo.kt` (version and release notes) for the shared module. */
@CacheableTask
abstract class GenerateAppReleaseInfo : ReleaseNotesTask() {
    @get:Input
    abstract val versionName: Property<String>

    @get:Input
    abstract val devBuild: Property<Boolean>

    @get:OutputDirectory
    abstract val outputDir: DirectoryProperty

    @TaskAction
    fun generate() {
        val dir = outputDir.get().asFile.resolve("de/geosphere/congregationplaner/release/generated")
        dir.deleteRecursively()
        dir.mkdirs()
        dir.resolve("AppReleaseInfo.kt").writeText(renderKotlin(versionName.get(), devBuild.get(), releases()))
    }
}

/** Writes the text document of all releases. */
abstract class WriteReleaseNotesDocument : ReleaseNotesTask() {
    @get:OutputFile
    abstract val outputFile: RegularFileProperty

    @TaskAction
    fun write() {
        outputFile.get().asFile.writeText(renderMarkdown(releases()))
    }
}
