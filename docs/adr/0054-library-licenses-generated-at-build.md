# ADR-0054: Liste der verwendeten Bibliotheken wird beim Bauen erzeugt

## Status
Accepted

## Context
Die App bindet rund 240 fremde Bibliotheken ein (direkt und über andere Bibliotheken), fast alle unter Apache-2.0, die verlangt, dass Lizenztext und Hinweis mit der App weitergegeben werden. Eine von Hand gepflegte Liste veraltet bei jedem Update. Erwogen wurden: eine Datei im Repository, die ein Gradle-Befehl schreibt und `check` auf Aktualität prüft (ein Handgriff bei jedem Update), ein eigenes Werkzeug in `buildSrc` (wie die Änderungsliste) und das Lizenz-Plugin von Google (nur Android).

## Decision
- Das Gradle-Plugin AboutLibraries (`com.mikepenz.aboutlibraries.plugin`) ermittelt in `shared` bei jedem Build Bibliotheken, Lizenzen und Lizenztexte und schreibt sie nach `build/generated/libraryDefinitions/files/aboutlibraries.json`. Das Verzeichnis ist das Compose-Ressourcenverzeichnis von `androidMain` und `jvmMain` (`commonMain` behält seine eigenen Ressourcen); deren Ressourcen-Tasks hängen vom Export ab. iOS hat die Liste nicht und zeigt eine leere Seite. Die Datei wird nicht eingecheckt.
- Abhängigkeiten, die nur `androidApp` oder `desktopApp` einbinden (WorkManager, `compose.desktop.currentOs`, `kotlinx-coroutines-swing`), sind zusätzlich in `shared` deklariert, damit das Plugin sie sieht. Neue Abhängigkeiten der App-Module gehören ebenfalls dorthin; `LibraryDefinitionsTest` prüft Stichproben.
- Fehlende Lizenztexte (z. B. die Go-Lizenz von re2j) liegen als JSON in `shared/aboutlibraries/licenses` (`collect.configPath`). Googles eigene SDK-Bedingungen (ASDKL, Play-Bedingungen) gibt es nur als Webseite; der Eintrag verlinkt sie.
- Gesammelt werden nur die Varianten `android` und `jvm` (`collect.filterVariants`): eine gemeinsame Liste für Android und Desktop, ohne Test- und iOS-Abhängigkeiten.
- Einstellungen → Allgemein → „Verwendete Bibliotheken“ zeigt die Liste mit der fertigen Ansicht `LibrariesContainer` (`aboutlibraries-compose-m3`) in einer `SidePage`; Antippen zeigt den Lizenztext.
- Die Seite fasst Bibliotheken einer Familie (Maven-Gruppe) mit gleicher Lizenz zu einem Eintrag zusammen (`mergedByFamily`, aus rund 240 werden rund 100 Einträge); jede Lizenz bleibt enthalten. Die Plugin-Einstellung `DuplicateRule.GROUP` hatte keine Wirkung.
- `LibraryDefinitionsTest` (jvmTest) prüft, dass die erzeugte Liste eine bekannte Bibliothek mit Lizenztext enthält und keine Bibliothek ohne Lizenz.

## Consequences
- Die Liste passt immer zur ausgelieferten APK bzw. MSI; niemand muss sie pflegen.
- Die Lizenztexte kommen aus dem Plugin selbst; der Export lief auch mit `--offline` gleich.
- Die mit der MSI gebündelte Java-Laufzeit (jpackage) steht nicht in der Liste.
- Bibliotheken, die eine Abhängigkeit zur Laufzeit mitbringt, stehen in der Liste, auch wenn R8 sie später entfernt (z. B. JUnit und Mockito aus `firebase-firestore` 27). Die Liste ist eher zu lang als zu kurz.
- Ändert sich die Lizenzlage (neue Lizenz ohne Angabe), schlägt `LibraryDefinitionsTest` fehl; fehlende Angaben werden dann per Plugin-Konfiguration ergänzt.
