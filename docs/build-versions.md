# Dev-Version und Version mit Versionsnummer bauen

Schritt für Schritt, unter Windows in PowerShell im Projektordner. Hintergrund: [ADR-0048](adr/0048-release-versions-from-git-tags.md); die Kurzfassung zum Abhaken steht in der [Release-Checkliste](release-checklist.md).

## Was ist was?

| | Dev-Version | Version mit Versionsnummer (Release) |
|---|---|---|
| Entsteht aus | jedem Stand **ohne** Release-Tag (oder mit lokalen Änderungen) | einem signierten Tag `vX.Y.Z` auf `master`, sauberer Arbeitsstand |
| Angezeigte Version | nächste Nummer mit `-dev`, z. B. `0.4.1-dev` | genau die Tag-Nummer, z. B. `0.4.1` |
| „Was ist neu“ / „Neu in Version …“ | wird nicht angezeigt | wird angezeigt |
| Handy (APK) | ja | ja |
| Desktop (MSI) | **nein**, das Paketieren bricht ab | ja |
| Jira-Version | keine | wird beim Push des Tags angelegt und freigegeben |
| Datenbank | Cloud | Cloud |

Nicht verwechseln: Die **Debug-App** (`installDebug`, Play-Knopf in Android Studio) spricht mit dem lokalen Firebase-Emulator. Dev- und Release-Version entstehen beide mit `installRelease` und sprechen mit der Cloud-Datenbank.

Die Versionsnummer berechnet Gradle selbst aus dem neuesten Tag; von Hand wird nirgends eine Nummer eingetragen.

## Voraussetzungen (einmalig)

- `keystore.properties` liegt im Projektordner (Signatur mit dem eigenen Schlüssel, siehe README, Abschnitt „Release-APK signieren“).
- Das Handy ist per USB oder WLAN-ADB verbunden: `adb devices` listet es als `device`.
- Für Releases: GPG-Schlüssel zum Signieren der Tags und die Jira-Secrets in GitHub (siehe Release-Checkliste, Abschnitt „Einmalig“).

## A. Dev-Version aufs Handy

1. Gewünschten Stand holen, meist den aktuellen `master`:
   ```powershell
   git checkout master
   git pull
   ```
2. Handy prüfen:
   ```powershell
   adb devices
   ```
3. Bauen und installieren:
   ```powershell
   .\gradlew.bat :androidApp:installRelease
   ```
   Nur die Datei bauen, ohne zu installieren: `.\gradlew.bat :androidApp:assembleRelease` → `androidApp\build\outputs\apk\release\androidApp-release.apk`.
4. Kontrolle: App → Einstellungen → Allgemein zeigt z. B. „Version 0.4.1-dev“.

Hinweise:
- Eine Dev-Version hat dieselbe interne Nummer (`versionCode`) wie das nächste Release; das Release lässt sich später ohne Deinstallation darüber installieren.
- Desktop als Dev-Version: nur zum Ausprobieren starten (`.\gradlew.bat :desktopApp:run`), nicht als MSI. Ein MSI mit Dev-Nummer würde das spätere echte Update unter Windows blockieren, deshalb verweigert Gradle es mit „Packaging needs a release tag“.

## B. Version mit Versionsnummer (Release)

1. **Stand vorbereiten:** Alle PRs für das Release sind gemergt; PRs mit sichtbaren Änderungen haben ihre Notiz in `release-notes/`.
   ```powershell
   git checkout master
   git pull
   git status
   ```
   `git status` muss „nothing to commit, working tree clean“ zeigen.
2. **Letzte Nummer nachsehen:**
   ```powershell
   git tag --list "v*" --sort=-v:refname
   ```
   Die oberste Zeile ist die letzte Version.
3. **Neue Nummer festlegen** (muss höher sein):
   - neue Funktionen → mittlere Zahl +1, letzte auf 0 (`v0.4.0` → `v0.5.0`)
   - nur Fehlerbehebungen → letzte Zahl +1 (`v0.4.0` → `v0.4.1`)
   - bis zum Go-live bleibt die erste Zahl 0; `v1.0.0` ist das Go-live
4. **Tag setzen und pushen** (Beispiel `v0.5.0`):
   ```powershell
   git tag -s v0.5.0 -m "0.5.0"
   git push origin v0.5.0
   ```
   Meldet `git tag -s` „Agent läuft nicht“, zuerst den GPG-Agenten starten:
   `& "C:\Program Files (x86)\GnuPG\bin\gpgconf.exe" --launch gpg-agent`
5. **Jira prüfen:** GitHub → Actions → Lauf „Release“ ist grün; in Jira ist die Version `0.5.0` freigegeben und enthält die Tickets.
6. **Handy:**
   ```powershell
   .\gradlew.bat :androidApp:installRelease
   ```
   oder nur bauen mit `:androidApp:assembleRelease` → `androidApp\build\outputs\apk\release\androidApp-release.apk`.
7. **Desktop (MSI):**
   ```powershell
   .\gradlew.bat :desktopApp:packageMsi
   ```
   Ergebnis in `desktopApp\build\compose\binaries\main\msi\`. Bricht es mit „Packaging needs a release tag“ ab, gibt es lokale Änderungen oder der Stand ist nicht der Tag: `git status` prüfen, notfalls `git checkout v0.5.0`.
8. **Kontrollieren:** App → Einstellungen → Allgemein zeigt „Version 0.5.0“; beim ersten Start erscheint einmal „Neu in Version 0.5.0“.
9. **Verteilen:** APK und MSI ablegen, z. B. in OneDrive unter `Datenaustausch\CongregationPlaner` als `CongregationPlaner-0.5.0.apk` und `Congregation Planer-0.5.0.msi`.
10. Optional die Änderungsliste als Text: `.\gradlew.bat :shared:releaseNotes` → `shared\build\release-notes\Aenderungen.md`.

## Wenn etwas schiefgeht

- **Falscher Tag, noch nicht gepusht:** `git tag -d v0.5.0` und neu setzen.
- **Falscher Tag, schon gepusht:** nicht löschen, die nächste Nummer taggen.
- **Handy meldet „App nicht installiert“ / Signaturkonflikt:** Die installierte App ist mit einem anderen Schlüssel signiert (z. B. die Debug-App). Einmal deinstallieren, dann neu installieren.
- **Version zeigt unerwartet `-dev`:** Es gibt Commits nach dem Tag oder lokale (auch neue, ungetrackte) Dateien. `git status` und `git describe --tags` prüfen.
