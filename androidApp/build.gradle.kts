import de.geosphere.congregationplaner.buildlogic.releaseVersion
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.util.Properties

plugins {
    alias(libs.plugins.androidApplication)
    id("com.google.gms.google-services") version "4.4.3"
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kover)
}

apply(from = "${rootProject.projectDir}/gradle/kover.gradle.kts")

kotlin {
    compilerOptions {
        jvmTarget = JvmTarget.JVM_11
    }
}
dependencies {
    implementation(projects.shared)

    implementation("com.google.firebase:firebase-analytics-ktx:22.3.0")
    implementation("com.google.firebase:firebase-auth-ktx:23.1.0")

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.work.runtime)
    implementation(libs.kotlinx.datetime)

    implementation(libs.compose.uiToolingPreview)
    debugImplementation(libs.compose.uiTooling)
}

android {
    namespace = "de.geosphere.congregationplaner"
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        applicationId = "de.geosphere.congregationplaner"
        minSdk = libs.versions.android.minSdk.get().toInt()
        targetSdk = libs.versions.android.targetSdk.get().toInt()
        // From the newest release tag vX.Y.Z (ADR-0048).
        versionCode = releaseVersion().versionCode
        versionName = releaseVersion().name
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
    // Release uses the own keystore from keystore.properties; without it (e.g. CI) it falls back to the debug key.
    val keystorePropertiesFile = rootProject.file("keystore.properties")
    val releaseSigning =
        if (keystorePropertiesFile.exists()) {
            val keystoreProperties = Properties().apply { keystorePropertiesFile.inputStream().use { load(it) } }
            signingConfigs.create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        } else {
            signingConfigs.getByName("debug")
        }
    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            signingConfig = releaseSigning
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}