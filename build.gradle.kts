plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.aboutlibraries) apply false
    alias(libs.plugins.androidApplication) apply false
    alias(libs.plugins.androidMultiplatformLibrary) apply false
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.kover)
    // SonarQube Gradle plugin for code quality analysis
    alias(libs.plugins.sonarcube)
}

// --- Central exclusion definitions ---
val koverExclusions = listOf(
    "de.geosphere.congregationplaner.AppKt",
    "de.geosphere.congregationplaner.Greeting",
    "de.geosphere.congregationplaner.MainKt",
    "de.geosphere.congregationplaner.MainActivity",
    "de.geosphere.congregationplaner.MainViewControllerKt",
    // Pure preview data for @Preview composables
    "*PreviewDataKt",
)

val koverAnnotationExclusions = listOf(
    "androidx.compose.runtime.Composable",
    "androidx.compose.ui.tooling.preview.Preview",
    "org.jetbrains.compose.ui.tooling.preview.Preview"
)

val sonarExclusions = listOf(
    "**/App.kt",
    "**/Greeting.kt",
    "**/main.kt",
    "**/MainActivity.kt",
    "**/MainViewController.kt",
    "**/iosMain/**",
    "**/src/iosMain/**",
    "shared/src/iosMain/**",
    // Pure preview data for @Preview composables
    "**/*PreviewData.kt",
    // Pure Compose UI without unit tests: Kover counts lambdas in @Composable functions despite the annotation
    "**/*Content.kt",
    "**/ListDetailNavigation.kt",
    "**/YearlyMeetingTimesEditor.kt",
    "**/CongregationSelector.kt",
    "**/UserAccessGateScreen.kt",
    // Compose frame, area views and vector icons of the main navigation; selection and visibility are tested in
    // AppNavigationViewModel
    "**/AppScaffold.kt",
    // Display of the back stack (NavDisplay); passing on the current content is checked by AppScaffoldTest (Compose UI
    // test)
    "**/AppNavDisplay.kt",
    // Routes only wire graph, ViewModel and screen (rememberScopedViewModel, ScopedViewModelTest); the logic is tested
    // in
    // the ViewModels
    "**/*Route.kt",
    "**/AreaScreens.kt",
    "**/NavigationIcons.kt",
    // Shared Compose building blocks of the list/detail views and the pure Compose files of the maintenance pages
    "**/ListDetailPane.kt",
    "**/SelectableListCard.kt",
    // Vector icons (delete, edit) of the list entries, pure path data like the navigation icons
    "**/ListIcons.kt",
    // Contact icons (pure path data) and Compose contact menu; the menu entries are tested in ContactMenuEntriesTest
    "**/ContactIcons.kt",
    "**/SpeakerContactMenu.kt",
    "**/CongregationDetail.kt",
    "**/TalkScheduleScreen.kt",
    "**/TalkSlotEditor.kt",
    // Compose cards and week event menu of the slot editor; the shown selection is tested in weekEventSelection
    "**/SlotEditorCards.kt",
    // Pure Compose picker dialog; search and free entry (matching, freeEntryOf) are tested in TalkPickerSearchTest
    "**/TalkPickerDialog.kt",
    // Compose input and picker dialog of the talk numbers; sorting, applying the selection and toggling
    // (sortedTalkText, withTalkSelection, toggled) are tested in TalkTitleLinesTest
    "**/TalkNumbersInput.kt",
    // Start, sign-in and listeners of the Firebase SDK on the desktop (CP-217); needs a running emulator, which CI does
    // not
    // have. The translation into the REST format (RestValuesTest) and the hookup in the repository are tested
    "**/DesktopLiveFirestore.kt",
    // Compose row of the cut-off dates with date picker; label (cutoffLabel) and saving are tested
    "**/PlanningCutoffRow.kt",
    // Compose dialog "assign day" with list and calendar; paging, free days and day search are tested in
    // AssignDayCalendarTest
    "**/AssignDayDialog.kt",
    // Compose rows of the picker dialogs; order, blocking and hint text (Suggestion) are tested
    "**/SuggestionRows.kt",
    // Compose hint and swap dialog when rescheduling; flow (ReassignHolder) and texts are tested
    "**/ReassignViews.kt",
    // Bottom sheet and detail content of the week plan: pure Compose shells around the editor; navigation is tested
    "**/SlotEditorSheet.kt",
    "**/SlotDetailContent.kt",
    // Compose shell for the swipe actions on a slot; contact and links are tested in SpeakerContact and slotContact
    "**/SwipeableSlotItem.kt",
    // Pure Compose form "my profile"; inputs and saving are tested in OwnProfileViewModel
    "**/OwnProfileSection.kt",
    // Pure Compose form of the WhatsApp templates; editing and saving are tested in MessageTemplatesViewModel
    "**/MessageTemplatesSection.kt",
    // Compose shell for drag-to-sort; target position, making room and auto-scroll are tested in ReorderMath
    "**/ReorderableColumn.kt",
    // Pure Compose dialogs for taking over speakers and linking an account; the flows are tested in
    // MemberTransferHolder
    "**/MemberTransferDialogs.kt",
    // Pure Compose sign-in form; comparing e-mail and password is tested in RegisterUseCase
    "**/CredentialsForm.kt",
    // Compose UI whose only new lines are the @ThemePreviews preview; the logic lives in ViewModels/models
    "**/ContactFields.kt",
    "**/TalkDateInput.kt",
    // Pure Compose pages (ADR-0045): icon, member and time pickers as well as the request forms; search,
    // selection and saving are tested in the ViewModels and search functions
    "**/EventIconPickerDialog.kt",
    "**/MemberPickerDialog.kt",
    "**/MeetingTimeInput.kt",
    "**/RequestDialogs.kt",
    "**/NewCongregationScreen.kt",
    // Pure Compose delete dialog and callback bundle with empty default lambdas; deleting is tested in the ViewModel
    "**/DeleteCongregationDialog.kt",
    "**/CongregationMetadataActions.kt",
    // Callback bundle of the event maintenance with empty default lambdas; the actions are tested in the ViewModel
    "**/SpecialEventActions.kt",
    // Callback bundle of the request overview with empty default lambdas; the actions are tested in the ViewModel
    "**/SpeakerRequestsActions.kt",
    // Import: the Swing file dialog needs a display, ImportGraph is pure DI wiring, Android only has the stub
    "**/SwingImportFileSource.kt",
    "**/ImportGraph.kt",
    "**/AndroidImportFileSource.kt",
    // Notifications (ADR-0035): androidApp has no tests in the pipeline, the files only call Android APIs
    // (Firebase start, WorkManager, NotificationCompat); the poll is tested in CheckNewNotificationsUseCase.
    // NotificationGraph is pure DI wiring.
    "**/CongregationPlanerApplication.kt",
    "**/NotificationCheckWorker.kt",
    "**/NotificationPresenter.kt",
    "**/NotificationGraph.kt",
    // Notice PDF (ADR-0041): DI wiring, callback bundle with empty default lambdas and platform-bound files
    // (PDF rendering with Android/AWT classes, file dialogs); the logic is tested in ViewModel, use cases and layout
    "**/TalkNoticeGraph.kt",
    "**/TalkNoticeActions.kt",
    "**/AndroidNoticePdfRenderer.kt",
    "**/DesktopNoticePdfRenderer.kt",
    "**/*NoticeFileSource.kt",
    // Android phone book (ContentResolver) and activity results without unit tests; the mapping speaker → contact is
    // tested in SaveSpeakerToPhoneContactsUseCaseTest
    "**/AndroidPhoneContactsRepository.kt",
    "**/ActivityResults.kt",
    // Pure Compose row "add to contacts"; visibility and saving are tested in ExternalDirectoryViewModelTest
    "**/SaveToContactsRow.kt",
    // Pure Compose section "possible speakers"; list, permissions and texts are tested in
    // FindPotentialSpeakersUseCaseTest,
    // TalkHistoryViewModelTest and PotentialSpeakerTextsTest
    "**/PotentialSpeakersSection.kt",
    // Pure Compose building blocks of the "how long ago" scale (stripe, chip, tile, lock, legend); colours and texts
    // are tested in RecencyColorsTest, RecencyBadgeTest and TalkHistoryTextsTest
    "**/RecencyDecorations.kt",
    // Page "used libraries" (pure Compose display); loading the list is checked by LibraryDefinitionsTest
    "**/OpenSourceLicenses.kt",
    // Exclude theming and ui modules from coverage
    "theming/**",
    "ui/**"
)

// Do not analyse subprojects separately – prevents double indexing
// when sonar.sources is set at the root in addition to Gradle auto-detection.
subprojects {
    sonar {
        isSkipProject = true
    }
}

// Set the KMP source sets (commonMain, jvmMain, …) explicitly so that SonarCloud can map the
// Kover reports (package + file name) to the source files.
// Only real src/<sourceSet>/kotlin folders – no build/ artifacts.
fun collectKotlinSourceDirs(includeTests: Boolean): String =
    subprojects.flatMap { project ->
        val srcDir = project.file("src")
        if (!srcDir.exists()) {
            emptyList<String>()
        } else {
            srcDir.walkTopDown()
                .maxDepth(2)
                .filter { it.isDirectory && it.name == "kotlin" }
                .filter { dir ->
                    val sourceSet = dir.parentFile.name
                    val isTestSourceSet = sourceSet.endsWith("Test") || sourceSet == "test"
                    isTestSourceSet == includeTests
                }
                .map { it.relativeTo(rootDir).invariantSeparatorsPath }
                .toList()
        }
    }.distinct().sorted().joinToString(",")

val koverInstrumentedTestTasks = listOf(
    "jvmTest",
    "testAndroidHostTest",
    "test",
)

// Central exclusion for Kover (applies to all modules)
allprojects {
    plugins.withId("org.jetbrains.kotlinx.kover") {
        configure<kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension> {
            reports {
                filters {
                    excludes {
                        // Use the central list for annotations (e.g. @Composable)
                        koverAnnotationExclusions.forEach { annotatedBy(it) }

                        // Use the central list for classes
                        classes(koverExclusions)
                    }
                }
            }
        }
    }

    // IMPORTANT: set the exclusions per project for Sonar as well
    plugins.withId("org.sonarqube") {
        configure<org.sonarqube.gradle.SonarExtension> {
            properties {
                property("sonar.coverage.exclusions", sonarExclusions.joinToString(","))
            }
        }
    }
}


sonar {
    properties {
        property("sonar.projectKey", "GeosphereWeb_CongregationPlaner")
        property("sonar.organization", "geosphereweb")
        property("sonar.host.url", "https://sonarcloud.io")
        property("sonar.projectName", "CongregationPlaner")
        property("sonar.projectVersion", "1.0.0")
        property("sonar.sourceEncoding", "UTF-8")
        
        // Exclude build folders and non-source files
        property("sonar.exclusions", "**/build/**,**/.gradle/**,**/iosApp/**,**/theming/**,**/ui/**,**/*.png,**/*.xml")

        property("sonar.sources", collectKotlinSourceDirs(includeTests = false))
        property("sonar.tests", collectKotlinSourceDirs(includeTests = true))

        // Import module reports directly so Android/KMP source coverage is not lost
        // while merging reports from modules with overlapping source file names.
        property(
            "sonar.coverage.jacoco.xmlReportPaths",
            listOf(
                "shared/build/reports/kover/report.xml",
                "androidApp/build/reports/kover/report.xml",
                "desktopApp/build/reports/kover/report.xml",
            ).joinToString(","),
        )

        // Use the central list of coverage exclusions at the root too
        property("sonar.coverage.exclusions", sonarExclusions.joinToString(","))
        
        // Use the system Java for scanning to avoid 403 JRE provisioning error
        property("sonar.scanner.skipJreProvisioning", "true")
    }
}

// Configure Kover merged XML report if available (Kover >= 0.9.x provides a merged report task).
// If the official `koverMergedXmlReport` task is present at evaluation time, prefer it.
// Otherwise, fall back to a lightweight merger that concatenates module reports.
gradle.projectsEvaluated {
    subprojects.forEach { sp ->
        sp.tasks.findByName("koverXmlReport")?.let { koverTask ->
            koverInstrumentedTestTasks.forEach { testTaskName ->
                sp.tasks.findByName(testTaskName)?.let { koverTask.dependsOn(it) }
            }
        }
    }

    // try to find the official merged task provided by the Kover plugin
    val officialMerged = tasks.findByName("koverMergedXmlReport")

    if (officialMerged != null) {
        // Make sure each module's koverXmlReport runs before the merged task
        tasks.named("koverMergedXmlReport") {
            // ensure subprojects with koverXmlReport are executed first
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverXmlReport")?.let { dependsOn(it) }
            }

            // After the official merged task runs, copy the result to a stable path
            doLast {
                val defaultLocation = file("${'$'}{buildDir}/reports/kover/report.xml")
                val target = file("${'$'}{buildDir}/reports/kover/merged/report.xml")
                if (defaultLocation.exists()) {
                    target.parentFile.mkdirs()
                    defaultLocation.copyTo(target, overwrite = true)
                }
            }
        }

        // Generate each module report before Sonar imports coverage.
        tasks.named("sonar") {
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverXmlReport")?.let { dependsOn(it) }
            }
        }
    } else {
        // Fallback: create a simple merger similar to the previous implementation
        tasks.register("mergeKoverXml") {
            group = "verification"
            description = "Merge per-module Kover XML reports into build/reports/kover/merged/report.xml"

            // Add explicit dependencies on the reports of the subprojects
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverXmlReport")?.let { dependsOn(it) }
            }

            val reports = files(
                "shared/build/reports/kover/report.xml",
                "androidApp/build/reports/kover/report.xml",
                "desktopApp/build/reports/kover/report.xml"
            )
            inputs.files(reports)
            val outFile = layout.buildDirectory.file("reports/kover/merged/report.xml")
            outputs.file(outFile)

            doLast {
                val out = outFile.get().asFile
                out.parentFile.mkdirs()
                out.writeText("<?xml version=\"1.0\" ?>\n<report name=\"Merged Coverage Report\">\n")
                reports.files.forEach { f ->
                    if (f.exists()) {
                        val text = f.readText()
                        // remove XML declaration and outer <report> wrapper so we only append package/class counters
                        val inner = text.substringAfter("<report").substringAfter(">").substringBeforeLast("</report>")
                        out.appendText(inner)
                    }
                }
                out.appendText("\n</report>\n")
            }
        }

        // Generate each module report before Sonar imports coverage.
        tasks.named("sonar") {
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverXmlReport")?.let { dependsOn(it) }
            }
        }
    }
}

// Create a merged HTML coverage report that collects per-module Kover HTML reports
// If Kover provides an official merged HTML task (koverMergedHtmlReport) use it,
// otherwise create a lightweight aggregator that runs every subproject's
// `koverHtmlReport` (if present) and copies their HTML output into
// `build/reports/kover/merged/html/<module>` with a small index page linking to them.
gradle.projectsEvaluated {
    val officialHtml = tasks.findByName("koverMergedHtmlReport")

    if (officialHtml != null) {
        tasks.named("koverMergedHtmlReport") {
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverHtmlReport")?.let { dependsOn(it) }
            }

            // copy the official output into a stable merged location
            doLast {
                val defaultDir = file("${'$'}{buildDir}/reports/kover/html")
                val targetDir = file("${'$'}{buildDir}/reports/kover/merged/html")
                if (defaultDir.exists()) {
                    targetDir.deleteRecursively()
                    defaultDir.copyRecursively(targetDir)
                }
            }
        }
    } else {
        tasks.register("koverMergedHtmlReport") {
            group = "verification"
            description = "Collect per-module Kover HTML reports into build/reports/kover/merged/html"
            // make sure each module's html report (if available) is generated first
            subprojects.forEach { sp ->
                sp.tasks.findByName("koverHtmlReport")?.let { dependsOn(it) }
            }

            doLast {
                val merged = file("${'$'}{buildDir}/reports/kover/merged/html")
                merged.deleteRecursively()
                merged.mkdirs()

                // copy each subproject's html report (if exists) to merged/<projectName>
                subprojects.forEach { sp ->
                    val src = file("${'$'}{sp.buildDir}/reports/kover/html")
                    if (src.exists()) {
                        val dest = File(merged, sp.name)
                        src.copyRecursively(dest, overwrite = true)
                    }
                }

                // also include this root project's html report if present
                val rootHtml = file("${'$'}{buildDir}/reports/kover/html")
                if (rootHtml.exists()) {
                    rootHtml.copyRecursively(File(merged, "root"), overwrite = true)
                }

                // write a minimal index.html linking to the collected reports
                val index = File(merged, "index.html")
                index.writeText(buildString {
                    append("<html><head><meta charset=\"utf-8\"/><title>Merged Coverage Reports</title></head><body>\n")
                    append("<h1>Merged Coverage Reports</h1>\n<ul>\n")
                    // add root link if exists
                    if (rootHtml.exists()) append("<li><a href=\"root/index.html\">root</a></li>\n")
                    subprojects.forEach { sp ->
                        val candidate = file("${'$'}{sp.buildDir}/reports/kover/html/index.html")
                        if (candidate.exists()) {
                            append("<li><a href=\"${sp.name}/index.html\">${sp.name}</a></li>\n")
                        }
                    }
                    append("</ul>\n</body></html>")
                })
            }
        }
    }
}
