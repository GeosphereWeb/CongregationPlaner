# ADR-0048: Release-Versionen aus Git-Tags, Änderungsliste aus Notiz-Dateien

## Status
Accepted

## Context
Alle Builds trugen dieselbe Version (`1.0`, MSI `1.0.0`). Auf dem Handy war nicht zu sehen, welcher Stand läuft, und Android sowie Windows installieren ein Update nur sauber, wenn die Versionsnummer steigt. Die Brüder in der Versammlung sollen außerdem erfahren, was neu ist, und Jira soll zeigen, welche Tickets in welchem Release sind.

## Decision
- Ein Release ist ein signierter Tag `vX.Y.Z` auf `master`. `buildSrc` liest `git describe` und leitet `versionName`, `versionCode = Major·10000 + Minor·100 + Patch` (Minor/Patch ≤ 99) und die MSI-Version ab. Ohne exakten Tag oder mit lokalen Änderungen gilt die nächste Patch-Version mit `-dev`; solche Builds werden nicht als MSI paketiert, weil Windows ein späteres Release gleicher Nummer sonst nicht installiert. Erstes Release: `v0.1.0`; bis zum Go-live bleibt Major 0, `v1.0.0` markiert das Go-live. Das bisher einzige installierte MSI (`1.0.0`, nur auf dem Entwicklerrechner) wird dafür einmal deinstalliert.
- Für Nutzer sichtbare Änderungen bringen eine Notiz `release-notes/CP-<nr>.md` mit (`Neu`/`Behoben` + ein Satz). Eine Notiz gehört zum ältesten Tag, der sie enthält. Gradle erzeugt daraus `AppReleaseInfo` in `shared` (fest in der App, ohne Netz) und auf Wunsch ein Textdokument.
- Die App zeigt die Version unter Einstellungen → Allgemein mit „Was ist neu“ und nach einem Update einmal „Neu in Version …“; Dev- und Debug-Builds nie.
- Beim Push eines Tags pflegt `.github/workflows/release.yml` die Jira-Version: Tickets aus den Commit-Kopfzeilen seit dem vorigen Tag bekommen sie als Lösungsversion, die Version wird mit den Notizen freigegeben.

## Consequences
- Releases brauchen nur den Tag; Version, Jira und Änderungsliste folgen daraus. Ein vergessener Tag ergibt `-dev`-Builds statt falscher Release-Nummern.
- Texte für Nutzer werden im PR mit geprüft; ein Tippfehler lässt sich erst im nächsten Release korrigieren.
- Einmalige Einrichtung: Feld „Lösungsversionen“ im Layout des Vorgangstyps Task (in der neuen Jira-Oberfläche gibt es keinen Schalter „Releases“) und die GitHub-Secrets `JIRA_BASE_URL`, `JIRA_EMAIL`, `JIRA_API_TOKEN` (API-Token eines Kontos mit Projekt-Admin-Rechten).
- Der Configuration Cache wird bei jedem neuen Commit neu aufgebaut, weil die Version eine Eingabe ist.
