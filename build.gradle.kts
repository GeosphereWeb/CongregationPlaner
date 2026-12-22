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

// --- Zentrale Exclusions Definition ---
val koverExclusions = listOf(
    "de.geosphere.congregationplaner.AppKt",
    "de.geosphere.congregationplaner.Greeting",
    "de.geosphere.congregationplaner.MainKt",
    "de.geosphere.congregationplaner.MainActivity",
    "de.geosphere.congregationplaner.MainViewControllerKt",
    // Reine Vorschaudaten für @Preview-Composables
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
    // Reine Vorschaudaten für @Preview-Composables
    "**/*PreviewData.kt",
    // Reine Compose-Oberfläche ohne Unit-Tests: Lambdas in @Composable-Funktionen zählt Kover trotz Annotation mit
    "**/*Content.kt",
    "**/ListDetailNavigation.kt",
    "**/YearlyMeetingTimesEditor.kt",
    "**/CongregationSelector.kt",
    "**/UserAccessGateScreen.kt",
    // Compose-Rahmen, Bereichsansichten und Vektor-Icons der Hauptnavigation; Auswahl und Sichtbarkeit sind in AppNavigationViewModel getestet
    "**/AppScaffold.kt",
    // Anzeige des Backstacks (NavDisplay); das Weiterreichen des aktuellen Inhalts prüft AppScaffoldTest (Compose-UI-Test)
    "**/AppNavDisplay.kt",
    // Routen verdrahten nur Graph, ViewModel und Screen (rememberScopedViewModel, ScopedViewModelTest); Logik ist in
    // den ViewModels getestet
    "**/*Route.kt",
    "**/AreaScreens.kt",
    "**/NavigationIcons.kt",
    // Gemeinsame Compose-Bausteine der Listen-/Detailansichten und die reinen Compose-Dateien der Pflegeseiten
    "**/ListDetailPane.kt",
    "**/SelectableListCard.kt",
    // Vektor-Icons (Löschen, Bearbeiten) der Listeneinträge, wie die Navigations-Icons reine Pfaddaten
    "**/ListIcons.kt",
    // Kontakt-Icons (reine Pfaddaten) und Compose-Kontaktmenü; die Menüeinträge sind in ContactMenuEntriesTest getestet
    "**/ContactIcons.kt",
    "**/SpeakerContactMenu.kt",
    "**/CongregationDetail.kt",
    "**/TalkScheduleScreen.kt",
    "**/TalkSlotEditor.kt",
    // Compose-Karten und Wochenereignis-Menü des Termin-Editors; die angezeigte Auswahl ist in weekEventSelection getestet
    "**/SlotEditorCards.kt",
    // Reiner Compose-Auswahldialog; Suche und freier Eintrag (matching, freeEntryOf) sind in TalkPickerSearchTest getestet
    "**/TalkPickerDialog.kt",
    // Compose-Eingabe und Auswahldialog der Vortragsnummern; Sortieren, Auswahl übernehmen und Umschalten
    // (sortedTalkText, withTalkSelection, toggled) sind in TalkTitleLinesTest getestet
    "**/TalkNumbersInput.kt",
    // Start, Anmeldung und Listener des Firebase-SDK auf dem Desktop (CP-217); braucht einen laufenden Emulator, den
    // die CI nicht hat. Übersetzung ins REST-Format (RestValuesTest) und Anbindung im Repository sind getestet
    "**/DesktopLiveFirestore.kt",
    // Compose-Zeile der Stichtage mit Datumswähler; Beschriftung (cutoffLabel) und Speichern sind getestet
    "**/PlanningCutoffRow.kt",
    // Compose-Dialog „Tag zuweisen“ mit Liste und Kalender; Blättern, freie Tage und Tagessuche sind in
    // AssignDayCalendarTest getestet
    "**/AssignDayDialog.kt",
    // Compose-Zeilen der Auswahldialoge; Reihenfolge, Sperre und Hinweistext (Suggestion) sind getestet
    "**/SuggestionRows.kt",
    // Compose-Hinweis und Tausch-Dialog beim Umplanen; Ablauf (ReassignHolder) und Texte sind getestet
    "**/ReassignViews.kt",
    // Bottom-Sheet und Detailinhalt des Wochenplans: reine Compose-Hüllen um den Editor; Navigation ist getestet
    "**/SlotEditorSheet.kt",
    "**/SlotDetailContent.kt",
    // Compose-Hülle für die Wisch-Aktionen am Termin; Kontakt und Links sind in SpeakerContact und slotContact getestet
    "**/SwipeableSlotItem.kt",
    // Reines Compose-Formular „Mein Profil“; Eingaben und Speichern sind in OwnProfileViewModel getestet
    "**/OwnProfileSection.kt",
    // Reines Compose-Formular der WhatsApp-Vorlagen; Bearbeiten und Speichern sind in MessageTemplatesViewModel getestet
    "**/MessageTemplatesSection.kt",
    // Compose-Hülle für das Sortieren per Ziehen; Zielstelle, Ausweichen und Mitscrollen sind in ReorderMath getestet
    "**/ReorderableColumn.kt",
    // Reine Compose-Dialoge für Redner übernehmen und Konto verknüpfen; die Abläufe sind in MemberTransferHolder getestet
    "**/MemberTransferDialogs.kt",
    // Reines Compose-Formular der Anmeldung; der Vergleich von E-Mail und Passwort ist in RegisterUseCase getestet
    "**/CredentialsForm.kt",
    // Compose-Oberfläche, deren einzige neue Zeilen die @ThemePreviews-Vorschau sind; Logik liegt in ViewModels/Modellen
    "**/ContactFields.kt",
    "**/TalkDateInput.kt",
    // Reine Compose-Seiten (ADR-0045): Icon-, Mitglieder- und Uhrzeitauswahl sowie die Anfrage-Formulare; Suche,
    // Auswahl und Speichern sind in den ViewModels und Suchfunktionen getestet
    "**/EventIconPickerDialog.kt",
    "**/MemberPickerDialog.kt",
    "**/MeetingTimeInput.kt",
    "**/RequestDialogs.kt",
    "**/NewCongregationScreen.kt",
    // Reiner Compose-Löschdialog und Callback-Bündel mit leeren Standard-Lambdas; Löschen ist im ViewModel getestet
    "**/DeleteCongregationDialog.kt",
    "**/CongregationMetadataActions.kt",
    // Callback-Bündel der Ereignis-Pflege mit leeren Standard-Lambdas; die Aktionen sind im ViewModel getestet
    "**/SpecialEventActions.kt",
    // Callback-Bündel der Anfragen-Übersicht mit leeren Standard-Lambdas; die Aktionen sind im ViewModel getestet
    "**/SpeakerRequestsActions.kt",
    // Import: Swing-Dateidialog braucht ein Display, ImportGraph ist reine DI-Verdrahtung, Android hat nur den Stub
    "**/SwingImportFileSource.kt",
    "**/ImportGraph.kt",
    "**/AndroidImportFileSource.kt",
    // Benachrichtigungen (ADR-0035): androidApp hat keine Tests in der Pipeline, die Dateien rufen nur Android-APIs
    // auf (Firebase-Start, WorkManager, NotificationCompat); die Abfrage ist in CheckNewNotificationsUseCase getestet.
    // NotificationGraph ist reine DI-Verdrahtung.
    "**/CongregationPlanerApplication.kt",
    "**/NotificationCheckWorker.kt",
    "**/NotificationPresenter.kt",
    "**/NotificationGraph.kt",
    // Aushang-PDF (ADR-0041): DI-Verdrahtung, Callback-Bündel mit leeren Standard-Lambdas und plattformnahe Dateien
    // (PDF-Rendering mit Android-/AWT-Klassen, Datei-Dialoge); Logik ist in ViewModel, UseCases und Layout getestet
    "**/TalkNoticeGraph.kt",
    "**/TalkNoticeActions.kt",
    "**/AndroidNoticePdfRenderer.kt",
    "**/DesktopNoticePdfRenderer.kt",
    "**/*NoticeFileSource.kt",
    // Android-Telefonbuch (ContentResolver) und Activity-Ergebnisse ohne Unit-Tests; die Abbildung Redner → Kontakt ist
    // in SaveSpeakerToPhoneContactsUseCaseTest getestet
    "**/AndroidPhoneContactsRepository.kt",
    "**/ActivityResults.kt",
    // Reine Compose-Zeile „In Kontakte übernehmen“; Sichtbarkeit und Speichern sind in ExternalDirectoryViewModelTest getestet
    "**/SaveToContactsRow.kt",
    // Reiner Compose-Abschnitt „Mögliche Redner“; Liste, Rechte und Texte sind in FindPotentialSpeakersUseCaseTest,
    // TalkHistoryViewModelTest und PotentialSpeakerTextsTest getestet
    "**/PotentialSpeakersSection.kt",
    // Reine Compose-Bausteine der Skala „wie lange her“ (Streifen, Chip, Kachel, Schloss, Legende); Farben und Texte
    // sind in RecencyColorsTest, RecencyBadgeTest und TalkHistoryTextsTest getestet
    "**/RecencyDecorations.kt",
    // Seite „Verwendete Bibliotheken“ (reine Compose-Anzeige); das Laden der Liste prüft LibraryDefinitionsTest
    "**/OpenSourceLicenses.kt",
    // Exclude theming and ui modules from coverage
    "theming/**",
    "ui/**"
)

// Unterprojekte nicht separat analysieren – verhindert doppelte Indexierung,
// wenn sonar.sources am Root zusätzlich zu Gradle-Auto-Detect gesetzt ist.
subprojects {
    sonar {
        isSkipProject = true
    }
}

// KMP source sets (commonMain, jvmMain, …) explizit setzen, damit SonarCloud
// Kover-Reports (package + Dateiname) den Quelldateien zuordnen kann.
// Nur echte src/<sourceSet>/kotlin-Ordner – keine build/-Artefakte.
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

// Zentraler Ausschluss für Kover (gilt für alle Module)
allprojects {
    plugins.withId("org.jetbrains.kotlinx.kover") {
        configure<kotlinx.kover.gradle.plugin.dsl.KoverProjectExtension> {
            reports {
                filters {
                    excludes {
                        // Nutze die zentrale Liste für Annotationen (z.B. @Composable)
                        koverAnnotationExclusions.forEach { annotatedBy(it) }

                        // Nutze die zentrale Liste für Klassen
                        classes(koverExclusions)
                    }
                }
            }
        }
    }

    // WICHTIG: Auch für Sonar die Exclusions pro Projekt setzen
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

        // Nutze die zentrale Liste für Coverage Exclusions auch am Root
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

            // Explizite Abhängigkeiten zu den Reports der Unterprojekte hinzufügen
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
