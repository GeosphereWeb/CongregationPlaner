import de.geosphere.congregationplaner.buildlogic.GenerateAppReleaseInfo
import de.geosphere.congregationplaner.buildlogic.ReleaseNotesTask
import de.geosphere.congregationplaner.buildlogic.WriteReleaseNotesDocument
import de.geosphere.congregationplaner.buildlogic.encodedTagSnapshots
import de.geosphere.congregationplaner.buildlogic.releaseVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidMultiplatformLibrary)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kover)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.aboutlibraries)
    id("dev.zacsweers.metro") version "1.2.1"
}

apply(from = "${rootProject.projectDir}/gradle/kover.gradle.kts")

// Library list with licenses for "Verwendete Bibliotheken", generated on every build (not checked in).
val libraryDefinitionsDir = layout.buildDirectory.dir("generated/libraryDefinitions")

aboutLibraries {
    collect {
        // Missing license texts (e.g. the Go license of re2j) are added in shared/aboutlibraries/licenses.
        configPath.set(file("aboutlibraries"))
        // Only what ships in the Android and desktop apps, not test or iOS dependencies.
        filterVariants.addAll("android", "jvm")
    }
    export {
        outputFile.set(libraryDefinitionsDir.map { it.file("files/aboutlibraries.json") })
        excludeFields.addAll("developers", "funding")
    }
}

compose.resources {
    publicResClass = true
    // commonMain keeps its own resources; the shipped targets get the generated list as their resource directory.
    customDirectory(sourceSetName = "androidMain", directoryProvider = libraryDefinitionsDir)
    customDirectory(sourceSetName = "jvmMain", directoryProvider = libraryDefinitionsDir)
}
// The custom resource directories are the plugin's output, so their resource tasks must run the export first.
tasks.matching { it.name.endsWith("ForAndroidMain") || it.name.endsWith("ForJvmMain") }.configureEach {
    dependsOn("exportLibraryDefinitions")
}

val releaseNotesInputs: ReleaseNotesTask.() -> Unit = {
    tags.set(encodedTagSnapshots())
    noteFiles.from(rootProject.fileTree("release-notes") { include("*.md") })
}

// Version and release notes for the app (ADR-0048).
val generateAppReleaseInfo by tasks.registering(GenerateAppReleaseInfo::class) {
    releaseNotesInputs()
    versionName.set(releaseVersion().name)
    devBuild.set(releaseVersion().isDev)
    outputDir.set(layout.buildDirectory.dir("generated/releaseInfo/kotlin"))
}

// Text document of all releases: ./gradlew :shared:releaseNotes
tasks.register<WriteReleaseNotesDocument>("releaseNotes") {
    releaseNotesInputs()
    outputFile.set(layout.buildDirectory.file("release-notes/Aenderungen.md"))
}

kotlin {
    // Desktop and Android share JVM-only code (java.util.zip for the Excel files) in jvmAndAndroidMain.
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("jvmAndAndroid") {
                withJvm()
                withCompilations { it.target.platformType == KotlinPlatformType.androidJvm }
            }
        }
    }

    listOf(
        iosArm64(),
        iosSimulatorArm64(),
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    jvm()

    androidLibrary {
        namespace = "de.geosphere.congregationplaner.shared"
        compileSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()

        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
        }
        androidResources {
            enable = true
        }
        withHostTest {
            isIncludeAndroidResources = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            // Also used by androidApp; declared here so the library list of "Verwendete Bibliotheken" includes it.
            implementation(libs.androidx.work.runtime)
            // System file dialog for the Excel import and export (Activity Result API).
            implementation(libs.androidx.activity.compose)
            // FileProvider for the calendar file shared with WhatsApp.
            implementation(libs.androidx.core.ktx)
            implementation(libs.firebase.firestore)
            implementation("com.google.firebase:firebase-analytics-ktx:22.3.0")
            implementation("com.google.firebase:firebase-auth-ktx:23.1.0")
            implementation("androidx.credentials:credentials:1.5.0")
            implementation("androidx.credentials:credentials-play-services-auth:1.5.0")
            implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
            implementation(libs.compose.uiToolingPreview)
        }
        jvmMain.dependencies {
            // Also used by desktopApp; declared here so the library list of "Verwendete Bibliotheken" includes them.
            implementation(compose.desktop.currentOs)
            implementation(libs.kotlinx.coroutinesSwing)
            implementation(libs.gson)
            implementation(libs.firebase.java.sdk)
        }
        commonMain {
            kotlin.srcDir(generateAppReleaseInfo.map { it.outputDir })
        }
        commonMain.dependencies {
            implementation(projects.theming)
            implementation(libs.aboutlibraries.compose.m3)
            implementation(projects.uilib)
            implementation(libs.kotlinx.coroutinesCore)
            implementation(libs.compose.runtime)
            implementation(libs.compose.foundation)
            implementation(libs.compose.material3)
            implementation(libs.compose.material3.adaptive.layout)
            implementation(libs.compose.material3.adaptive.navigation)
            implementation(libs.compose.material3.adaptiveNavigationSuite)
            implementation(libs.compose.ui)
            implementation(libs.navigationevent.compose)
            implementation(libs.navigation3.ui)
            implementation(libs.compose.components.resources)
            implementation(libs.compose.uiToolingPreview)
            implementation(libs.kotlinx.datetime)
            implementation(libs.cryptography.core)
            implementation(libs.cryptography.provider.optimal)
            implementation(libs.androidx.lifecycle.viewmodelCompose)
            implementation(libs.androidx.lifecycle.runtimeCompose)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotest.assertions)
            implementation(libs.kotest.framework)
            implementation(libs.turbine)
            implementation(libs.kotlinx.coroutinesTest)
        }
        val jvmTest by getting {
            dependencies {
                implementation(libs.mockk)
                // Compose UI tests (runComposeUiTest) need the Skiko runtime of the own operating system
                implementation(libs.compose.uiTest)
                implementation(compose.desktop.currentOs)
            }
        }
        val androidHostTest by getting {
            dependencies {
                implementation(libs.mockk)
            }
        }
    }
}

dependencies {
    androidRuntimeClasspath(libs.compose.uiTooling)
}

// ktlint configuration
ktlint {
    version.set("1.3.0")
    verbose.set(false)
    android.set(false)
    outputToConsole.set(true)
    coloredOutput.set(true)
    ignoreFailures.set(false)
    filter {
        exclude("**/generated/**")
    }
}

// detekt configuration
detekt {
    toolVersion = "1.23.6"
    config.setFrom("${rootProject.projectDir}/config/detekt/detekt.yml")
    // The KMP plugin has no src/main; analyze the shared and platform sources explicitly.
    source.setFrom(
        "src/commonMain/kotlin",
        "src/androidMain/kotlin",
        "src/jvmMain/kotlin",
        "src/jvmAndAndroidMain/kotlin",
        "src/iosMain/kotlin",
    )
    // Findings from before detekt analyzed these sources (CP-134); new code must not add entries.
    baseline = file("detekt-baseline.xml")
    buildUponDefaultConfig = true
//    allRules = false
    ignoreFailures = false
}

// Generated resource accessors are not ours to fix.
tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach { exclude("**/generated/**") }

// firebase-java-sdk bundles an old copy of androidx.savedstate; ahead of the real library it breaks Compose UI tests
// (NoSuchFieldError SavedStateRegistryController.Companion). Put it last so Compose finds the current classes.
tasks.named<Test>("jvmTest") {
    // UI tests assert the German texts; without this the machine's language picks another translation.
    systemProperty("user.language", "de")
    systemProperty("user.country", "DE")
    classpath = classpath.filter { !it.name.startsWith("firebase-java-sdk") } +
        classpath.filter { it.name.startsWith("firebase-java-sdk") }
}
