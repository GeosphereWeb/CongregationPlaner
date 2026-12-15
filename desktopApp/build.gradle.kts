import de.geosphere.congregationplaner.buildlogic.releaseVersion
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

/**
 * Firebase project and web API key for the installed app, which finds no `.env` next to it: read at build time from
 * the environment or the project's `.env` and passed as JVM properties (`DesktopEnv` reads them). Never committed;
 * emulator settings are left out on purpose, an installed app always talks to the cloud.
 */
fun firebaseConfigProperty(key: String, property: String): String? {
    val value = System.getenv(key)?.takeIf { it.isNotBlank() }
        ?: rootProject.file(".env").takeIf { it.isFile }?.readLines()
            ?.map { it.trim() }
            ?.firstOrNull { it.startsWith("$key=") }
            ?.substringAfter("=")?.trim()?.removeSurrounding("\"")?.removeSurrounding("'")
            ?.takeIf { it.isNotBlank() }
    return value?.let { "-D$property=$it" }
}

compose.desktop {
    application {
        mainClass = "de.geosphere.congregationplaner.MainKt"
        jvmArgs += listOfNotNull(
            firebaseConfigProperty("FIREBASE_PROJECT_ID", "firebase.projectId"),
            firebaseConfigProperty("FIREBASE_WEB_API_KEY", "firebase.webApiKey"),
        )

        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            // Shown as program name in Windows (Apps, start menu) and in the MSI file name (CP-252).
            packageName = "Congregation Planer"
            // Publisher under Windows → Apps.
            vendor = "Werner Schröter geosphere.de"
            windows {
                // The Android launcher icon with rounded corners, 16–256 px.
                iconFile.set(project.file("icons/app-icon.ico"))
                menu = true
                menuGroup = "Congregation Planer"
                shortcut = true
                // Fixed, so a later release replaces the installed one even if the name changes; never change it.
                upgradeUuid = "3a802be7-e68f-4e04-969c-fcfc6292aaa9"
            }
            // Release tag vX.Y.Z (ADR-0048); dev builds are never packaged (see below), the placeholder only keeps
            // the configuration valid for `run`.
            packageVersion = releaseVersion().takeUnless { it.isDev }?.number ?: "1.0.0"
            // From `suggestRuntimeModules`: the REST client needs java.net.http, the Firestore cache java.sql (SQLite).
            modules(
                "java.compiler",
                "java.instrument",
                "java.naming",
                "java.net.http",
                "java.prefs",
                "java.sql",
                "jdk.unsupported",
            )
        }
    }
}

// An MSI with a -dev version would block the real release update on Windows: package only from a release tag.
tasks.matching { it.name.startsWith("package") }.configureEach {
    // A local value, not a script property: the configuration cache cannot serialize script references.
    val devVersion = releaseVersion().takeIf { it.isDev }?.name
    doFirst {
        if (devVersion != null) {
            throw GradleException(
                "Packaging needs a release tag vX.Y.Z on a clean checkout; this build is $devVersion. " +
                    "Install test builds as APK, run the desktop app with :desktopApp:run.",
            )
        }
    }
}
