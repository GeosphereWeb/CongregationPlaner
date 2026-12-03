import org.jetbrains.compose.desktop.application.dsl.TargetFormat
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.kotlinJvm)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kover)
}

apply(from = "${rootProject.projectDir}/gradle/kover.gradle.kts")

dependencies {
    implementation(projects.shared)
    implementation(projects.theming)

    implementation(compose.desktop.currentOs)
    implementation(libs.kotlinx.coroutinesSwing)

    implementation(libs.compose.uiToolingPreview)
    implementation(libs.compose.components.resources)
}

/**
 * firebase-java-sdk (CP-217, ADR-0042) bundles an old copy of androidx.savedstate that comes first on the classpath and
 * breaks Compose (NoSuchFieldError in SavedStateRegistryController); this drops the copy from that one jar.
 */
abstract class StripBundledSavedState : TransformAction<TransformParameters.None> {
    @get:InputArtifact
    abstract val inputArtifact: Provider<FileSystemLocation>

    override fun transform(outputs: TransformOutputs) {
        val input = inputArtifact.get().asFile
        if (!input.name.startsWith("firebase-java-sdk")) {
            outputs.file(input)
            return
        }
        ZipInputStream(input.inputStream()).use { zipIn ->
            ZipOutputStream(outputs.file("stripped-${input.name}").outputStream()).use { zipOut ->
                generateSequence { zipIn.nextEntry }
                    .filterNot { it.name.startsWith("androidx/savedstate/") }
                    .forEach { entry ->
                        zipOut.putNextEntry(ZipEntry(entry.name))
                        zipIn.copyTo(zipOut)
                        zipOut.closeEntry()
                    }
            }
        }
    }
}

val savedStateStripped = Attribute.of("de.geosphere.savedStateStripped", Boolean::class.javaObjectType)

dependencies {
    attributesSchema { attribute(savedStateStripped) }
    artifactTypes.getByName("jar") { attributes.attribute(savedStateStripped, false) }
    registerTransform(StripBundledSavedState::class) {
        from.attribute(savedStateStripped, false).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
        to.attribute(savedStateStripped, true).attribute(ArtifactTypeDefinition.ARTIFACT_TYPE_ATTRIBUTE, "jar")
    }
}

configurations.runtimeClasspath { attributes.attribute(savedStateStripped, true) }

compose.desktop {
    application {
        mainClass = "de.geosphere.congregationplaner.MainKt"

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "de.geosphere.congregationplaner"
            packageVersion = "1.0.0"
        }
    }
}