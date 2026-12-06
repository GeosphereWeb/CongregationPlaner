# ADR-0044: Navigation über einen Backstack mit Navigation 3

## Status
Accepted

## Context
Die Navigation kannte nur den festen Weg Unterbereich → Übersicht → Home. Nach einem Sprung zwischen Bereichen (z. B. von der Planung am Wochenende in die Vortragshistorie) führte Zurück deshalb zur Übersicht statt zum Ausgangspunkt. Android zeigte beim Zurückwischen keine Vorschau (Predictive Back).

## Decision
- Der Navigationszustand ist ein Backstack `List<AppRoute>` im `AppNavigationViewModel`; `AppScaffold` rendert ihn mit `NavDisplay` aus Navigation 3 (`org.jetbrains.androidx.navigation3`). Jeder Eintrag rendert seine eigene Route.
- Normales Öffnen (Leiste, Übersicht, Tabs) setzt den Stapel auf Home, Übersicht, Bereich zurück. Sprünge zwischen Bereichen legen auf; steht der Bereich schon im Stapel, wird ab dort abgeschnitten. Jeder Bereich steht höchstens einmal im Stapel.
- Bewusst ohne ViewModel je Backstack-Eintrag: Bereichs-ViewModels bleiben bei `rememberScopedViewModel` (ADR-0040), damit verdeckte Einträge keine Firestore-Abfragen halten.
- Das einmalige Anfrage-Ziel (`requestTarget`) liegt außerhalb des Stapels im Zustand.

## Consequences
- Zurück folgt dem Weg des Nutzers; der Stapel bleibt klein (höchstens Home, Übersicht und je Bereich ein Eintrag).
- Ein verdeckter Bereich wird beim Zurückkehren neu aufgebaut und lädt seine Daten neu; er steht dann wieder auf seiner Vorauswahl (z. B. die Planung beim nächsten Termin), nicht dort, wohin man zuletzt gescrollt hatte.
- Wechsel zwischen Einträgen laufen ohne Animation; nur während der Zurück-Geste sind zwei Einträge kurz gleichzeitig aktiv (kurz doppelte Abfragen).
- Auf großen Fenstern ist die zweite Spalte Teil jedes Eintrags; ihre Scrollposition beginnt nach einem Klick wieder oben.
- Der Zurück-Pfeil in der Kopfleiste geht wie das System-Zurück einen Eintrag zurück; auf dem Desktop ist er der einzige Weg zurück.
- Der Stapel wird nach einem Prozess-Ende nicht wiederhergestellt; die App startet dann auf Home.
- Die Listen-/Detailansichten innerhalb der Bereiche nutzen weiter ihren eigenen Navigator.
