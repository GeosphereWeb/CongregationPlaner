# Release-Checkliste

Schritt für Schritt zum Release; Hintergrund in [ADR-0048](adr/0048-release-versions-from-git-tags.md).

## Einmalig (vor dem ersten Release)

- [ ] Altes Desktop-Programm (MSI-Version 1.0.0) deinstallieren: Windows-Einstellungen → Apps; sonst installiert Windows die kleinere Version 0.x nicht darüber
- [ ] Jira: Feld „Lösungsversionen“ steht im Layout des Vorgangstyps Task (Bereichseinstellungen → Vorgangstypen → Task); einen Schalter „Releases“ gibt es in der neuen Oberfläche nicht
- [ ] Jira-API-Token erstellen: https://id.atlassian.com/manage-profile/security/api-tokens (Ablaufdatum notieren)
- [ ] GitHub → Settings → Secrets and variables → Actions → drei Secrets anlegen:
  - [ ] `JIRA_BASE_URL` = `https://geosphereweb.atlassian.net`
  - [ ] `JIRA_EMAIL` = E-Mail des Atlassian-Kontos
  - [ ] `JIRA_API_TOKEN` = der Token

## Für jedes Release

### 1. Stand vorbereiten
- [ ] Alle PRs für das Release sind gemergt
- [ ] PRs mit sichtbaren Änderungen haben eine Notiz in `release-notes/CP-<nr>.md`
- [ ] `git checkout master`
- [ ] `git pull`
- [ ] `git status` zeigt „nothing to commit, working tree clean“

### 2. Versionsnummer wählen
- [ ] Letzte Version nachsehen: `git tag --list "v*" --sort=-v:refname` (oberste Zeile)
- [ ] Neue Nummer festlegen (muss höher sein):
  - neue Funktionen → mittlere Zahl +1, letzte auf 0 (z. B. `v0.1.0` → `v0.2.0`)
  - nur Fehlerbehebungen → letzte Zahl +1 (z. B. `v0.2.0` → `v0.2.1`)
  - erstes Release: `v0.1.0`; bis zum Go-live bleibt die erste Zahl 0, `v1.0.0` ist das Go-live

### 3. Tag setzen und pushen
- [ ] Falls nötig GPG-Agent starten (PowerShell): `& "C:\Program Files (x86)\GnuPG\bin\gpgconf.exe" --launch gpg-agent`
- [ ] `git tag -s v0.2.0 -m "0.2.0"`
- [ ] `git push origin v0.2.0`

### 4. Jira prüfen
- [ ] GitHub → Actions → Lauf „Release“ ist grün
- [ ] Jira → Releases: Version `0.2.0` ist freigegeben, Tickets und Notizen stimmen
- [ ] Bei Warnungen im Log („skipped“): betroffene Tickets in Jira von Hand nachtragen

### 5. Apps bauen (auf dem Tag-Stand)
- [ ] Handy: `.\gradlew.bat :androidApp:installRelease` (Gerät angeschlossen) oder `:androidApp:assembleRelease` → `androidApp\build\outputs\apk\release\`
- [ ] Desktop: `.\gradlew.bat :desktopApp:packageMsi` → `desktopApp\build\compose\binaries\main\msi\`
- [ ] Bricht das MSI mit „Packaging needs a release tag“ ab: `git status` prüfen, ggf. `git checkout v0.2.0`

### 6. Kontrollieren und verteilen
- [ ] App → Einstellungen → Allgemein zeigt „Version 0.2.0“
- [ ] Beim ersten Start erscheint einmal „Neu in Version 0.2.0“
- [ ] Optional Änderungsliste als Text: `.\gradlew.bat :shared:releaseNotes` → `shared\build\release-notes\Aenderungen.md`
- [ ] APK und MSI in den freigegebenen Download-Ordner auf OneDrive legen; dort liegt nur die neueste Version, ältere bleiben im privaten Ordner. Den Ordner selbst nie ersetzen, sonst ändert sich der Link
- [ ] Nur wenn ältere Apps nicht mehr zur Datenbank passen: neue Version selbst installieren, dann „Globale Verwaltung → App-Version“ → Mindestversion erhöhen, erst danach Daten und Firestore-Regeln ändern ([ADR-0056](adr/0056-minimum-app-version-in-firestore.md))
- [ ] Zurück zur Arbeit: `git checkout master`

## Wenn etwas schiefgeht

- Falscher Tag, noch nicht gepusht: `git tag -d v0.2.0`, neu setzen
- Falscher Tag, schon gepusht: nicht löschen, einfach die nächste Nummer taggen
- Workflow „Release“ rot mit 401/403: Jira-Token abgelaufen → neuen Token erzeugen, nur `JIRA_API_TOKEN` ersetzen, Lauf in Actions neu starten
