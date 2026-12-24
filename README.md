# CongregationPlaner

[![CI](https://github.com/GeosphereWeb/CongregationPlaner/actions/workflows/ci.yml/badge.svg)](https://github.com/GeosphereWeb/CongregationPlaner/actions/workflows/ci.yml)
[![Firestore Rules Test](https://github.com/GeosphereWeb/CongregationPlaner/actions/workflows/firestore-rules.yml/badge.svg)](https://github.com/GeosphereWeb/CongregationPlaner/actions/workflows/firestore-rules.yml)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=GeosphereWeb_CongregationPlaner&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=GeosphereWeb_CongregationPlaner)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=GeosphereWeb_CongregationPlaner&metric=coverage)](https://sonarcloud.io/summary/new_code?id=GeosphereWeb_CongregationPlaner)
[![Security](https://sonarcloud.io/api/project_badges/measure?project=GeosphereWeb_CongregationPlaner&metric=security_rating)](https://sonarcloud.io/summary/new_code?id=GeosphereWeb_CongregationPlaner)

[![Version](https://img.shields.io/github/v/release/GeosphereWeb/CongregationPlaner?label=Version)](https://github.com/GeosphereWeb/CongregationPlaner/releases/latest)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Plattformen](https://img.shields.io/badge/Plattformen-Android%20%7C%20Desktop-3DDC84)

CongregationPlaner ist eine **Kotlin Multiplatform**-App mit **Compose Multiplatform** zur Planung und Verwaltung
von Versammlungen. Die App läuft auf **Android**, **iOS** und **Desktop (JVM)** und nutzt **Firebase
Authentication** sowie **Cloud Firestore** als Backend.

## ✨ Funktionen

- **Anmeldung & Registrierung** über Firebase Authentication (inkl. Auth-Emulator für Debug-Builds)
- **Freigabe-Gate**: Neue Nutzer werden mit `approved = false` angelegt und müssen erst freigeschaltet werden
- **Rollenbasierte Berechtigungen** (`ADMIN`, `SPEAKING_PLANER`, `SPEAKING_ASSISTANT`, `NONE` – *deny by default*)
- **Versammlungs-Metadaten**: Versammlungen anlegen, bearbeiten und löschen (Name, Wochentag und Uhrzeit
  der Zusammenkünfte unter der Woche und am Wochenende) – Schreibrechte nur für freigegebene Admins
- Gemeinsame UI für alle Plattformen mit eigenem Theme (Light/Dark) und wiederverwendbarer Komponenten-Bibliothek

> **Geplant:** Planung unter der Woche, Planung Wochenende, Dienste und Nutzerverwaltung
> (bereits als Navigationspunkte angelegt).

## 🧱 Tech-Stack

| Bereich           | Technologie                                                        |
|-------------------|--------------------------------------------------------------------|
| Sprache / Build   | Kotlin 2.4, Gradle Kotlin DSL, Version Catalog (`gradle/libs.versions.toml`) |
| UI                | Compose Multiplatform, Material 3                                   |
| Architektur       | MVVM nach Googles „Leitfaden zur App-Architektur“ (UI ⇄ ViewModel ⇄ UseCase ⇄ Repository) |
| DI                | [Metro](https://github.com/ZacSweers/metro)                         |
| Async             | Kotlin Coroutines & Flow                                            |
| Backend           | Firebase Auth, Cloud Firestore (Android: SDK, Desktop: REST-API)    |
| Tests             | kotlin-test, Kotest Assertions, MockK, Turbine                      |
| Qualität          | Kover, Detekt, ktlint, SonarCloud, CodeQL                           |

## 📁 Projektstruktur

```
CongregationPlaner/
├── androidApp/     # Android-Einstiegspunkt (MainActivity)
├── desktopApp/     # Desktop-Einstiegspunkt (main.kt)
├── iosApp/         # Xcode-Projekt, bindet das Shared-Framework ein
├── shared/         # Geteilte Logik + UI (KMP)
│   └── src/
│       ├── commonMain/   # Plattformunabhängiger Code
│       │   ├── auth/           # Firebase-Auth-Abstraktion
│       │   ├── congregation/   # Feature: Versammlungen (data / di / domain / presentation)
│       │   └── user/           # Feature: Nutzerzugriff & Berechtigungen
│       ├── androidMain/  # Firebase Android SDK (Auth, Firestore)
│       ├── jvmMain/      # Desktop: Firebase REST, .env-Konfiguration
│       └── iosMain/      # iOS-spezifische Implementierungen
├── theming/        # AppTheme, AppColors, AppDimensions, Gradients
├── uilib/          # Wiederverwendbare Compose-Komponenten (Buttons, Cards, Dialogs, …)
├── config/detekt/  # Detekt-Konfiguration
└── gradle/         # Version Catalog & Kover-Konfiguration
```

Jedes Feature folgt dem Schichtenaufbau `data` → `domain` (`model`, `repository`, `usecase`, `permission`)
→ `presentation` (Screens & ViewModels) mit einem Metro-Graph unter `di`.

Weiterführende Doku:

- [PROJEKT_INFO.md](PROJEKT_INFO.md) – KMP-Grundlagen & Projektkonventionen
- [theming/README.md](theming/README.md) und [uilib/README.md](uilib/README.md) – Module im Detail
- [KOVER_SETUP.md](KOVER_SETUP.md) – Coverage-Konfiguration
- [firebase/FIREBASE_AUTH_DEVICE_DEBUGGING.md](firebase/FIREBASE_AUTH_DEVICE_DEBUGGING.md) – Auth-Emulator auf echten Geräten
  (Kurzfassung im README-Abschnitt [Lokaler Firebase-Emulator](#-lokaler-firebase-emulator-inkl-echtes-android-gerät))
- [CLAUDE.md](CLAUDE.md) – Architektur- & Coding-Richtlinien

## 🚀 Einrichtung

### Voraussetzungen

- JDK 17+
- Android Studio (aktuelle Version) mit Kotlin-Multiplatform-Plugin
- Für iOS: macOS mit Xcode

### Firebase-Konfiguration

Die Firebase-Konfigurationsdateien sind **nicht** im Repository enthalten und müssen lokal abgelegt werden:

| Plattform | Datei                                       |
|-----------|---------------------------------------------|
| Android   | `androidApp/google-services.json`           |
| iOS       | `iosApp/iosApp/GoogleService-Info.plist`    |
| Desktop   | `.env` im Projekt-Root                      |

Für Desktop wird die `.env` automatisch im aktuellen Verzeichnis und den übergeordneten Verzeichnissen gesucht;
Umgebungsvariablen funktionieren ebenfalls. Eine Vorlage mit Platzhaltern liegt als `.env.example` im Projekt-Root: nach
`.env` kopieren und die Werte eintragen (die `.env` selbst ist von Git ignoriert):

```dotenv
FIREBASE_WEB_API_KEY=...
FIREBASE_PROJECT_ID=...
# Welche Datenbank? true = lokale Emulatoren, false = Online-Datenbank (Anmeldung und Firestore zugleich)
FIREBASE_USE_EMULATOR=true
# Optional: Auth-Emulator
FIREBASE_AUTH_EMULATOR_ENABLED=true
FIREBASE_AUTH_EMULATOR_HOST=127.0.0.1
FIREBASE_AUTH_EMULATOR_PORT=9099
```

Der Schalter `FIREBASE_USE_EMULATOR` hat Vorrang vor den einzelnen Emulator-Variablen. Ohne ihn folgt die Anmeldung den
Auth-Variablen, Firestore nutzt den Emulator, sobald ein Firestore-Emulator-Host gesetzt ist oder die Anmeldung den
Emulator nutzt; ohne jede Emulator-Einstellung gehen beide online (ADR-0021, ADR-0043).

**Installer (MSI):** `./gradlew :desktopApp:packageMsi` übernimmt `FIREBASE_PROJECT_ID` und `FIREBASE_WEB_API_KEY` aus
der Umgebung oder der `.env` ins Paket; die installierte App arbeitet immer online.

**Desktop gegen die Online-Datenbank** (z. B. für den Import): `FIREBASE_USE_EMULATOR=false`, dazu `FIREBASE_PROJECT_ID`
und `FIREBASE_WEB_API_KEY` des Online-Projekts in der `.env`. Die App meldet sich dann online an, und die
Firestore-Rules gelten mit dem Konto des Nutzers. Die Desktop-App fragt Daten alle 15 Sekunden ab; das verursacht
online Lesezugriffe, solange ein Bereich offen ist.

In der CI werden die Dateien aus den Secrets `GOOGLE_SERVICES_JSON_BASE64` und `IOS_GOOGLE_SERVICES_BASE64`
wiederhergestellt (Base64 erzeugen: `base64 -w 0 < datei`).

### Firestore-Datenmodell

| Collection                                                                              | Inhalt                  |
|-----------------------------------------------------------------------------------------|-------------------------|
| `users`                                                                                 | Nutzer, Rolle, Freigabe |
| `region/{id}/subregion/{id}/branch/{id}/country/{id}/circuit/{id}/congregation`        | Versammlungs-Metadaten  |

Organisationsebenen: Region → Subregion → Zweig → Land → Kreis → Versammlung (siehe ADR-0026).

> Die Berechtigungsprüfung in der App ersetzt **keine** Firestore Security Rules – diese müssen die Regeln
> serverseitig ebenfalls durchsetzen.

## 🔥 Lokaler Firebase-Emulator (inkl. echtes Android-Gerät)

Debug-Builds der Android-App sprechen nicht mit dem echten Firebase-Projekt, sondern mit dem lokalen
**Firebase Emulator** auf dem Entwicklungsrechner:

| Dienst         | Port   | Verwendung                              |
|----------------|--------|-----------------------------------------|
| Authentication | `9099` | Anmeldung & Registrierung               |
| Firestore      | `8080` | Mitglieder, Versammlungen, Organisation |
| Emulator-UI    | `4000` | Konten und Dokumente ansehen/bearbeiten |

Release-Builds nutzen immer direkt Firebase, der Emulator wird nur in debuggbaren Builds aktiviert.

### 1. Emulator starten

Voraussetzung: [Firebase CLI](https://firebase.google.com/docs/cli) (`npm install -g firebase-tools`). Alle
Firebase-Dateien liegen im Ordner `firebase/`: `firebase/firebase.json` startet Auth (`9099`), Firestore (`8080`) und
die UI (`4000`) und lädt dabei `firebase/firestore.rules`, damit neue Felder lokal gespeichert werden können. Aus dem
Ordner `firebase/`:

```bash
cd firebase
firebase emulators:start --only auth,firestore --project <deine-Projekt-ID> --import ./emulator-data --export-on-exit
```

Nach einer Änderung an `firestore.rules` den Emulator neu starten. `firebase/emulator-data` ist per `.gitignore`
ausgeschlossen; die Rules prüft zusätzlich `node firebase/rules-test/run.mjs` (aus dem Repo-Root).

`--import` und `--export-on-exit` sorgen dafür, dass Auth-Konten **und** Firestore-Daten einen Neustart überleben.
Ohne diese Optionen sind nach jedem Neustart alle Konten und Daten weg, und der Login schlägt fehl.

### 2. Android-Emulator (AVD) oder physisches Gerät verbinden

Die Debug-App erwartet den Emulator unter `127.0.0.1` (siehe `androidApp/src/debug/AndroidManifest.xml`,
`firebase_auth_emulator_host`). Auf einem Android-Gerät bedeutet `127.0.0.1` aber **das Gerät selbst**, nicht den
Rechner. Deshalb müssen die Ports per ADB vom Gerät zum Rechner weitergeleitet werden:

1. **USB-Debugging aktivieren:** Entwickleroptionen freischalten (7× auf die *Build-Nummer* tippen), dann
   *Entwickleroptionen → USB-Debugging* einschalten.
2. **Gerät per USB anschließen** und die Debugging-Abfrage am Gerät bestätigen.
3. **Verbindung prüfen:** das Gerät muss als `device` erscheinen (nicht als `unauthorized`):

   ```bash
   adb devices
   ```

4. **Ports weiterleiten:** beide Befehle sind nötig, sonst klappt zwar der Login, aber nicht der Firestore-Zugriff:

   ```bash
   adb reverse tcp:9099 tcp:9099   # Auth
   adb reverse tcp:8080 tcp:8080   # Firestore
   ```

5. **Kontrollieren:**

   ```bash
   adb reverse --list
   ```

   Erwartet werden Einträge für `tcp:9099` und `tcp:8080`.
6. **Debug-App starten.** Im Logcat (Filter `FirebaseAuth`) steht dann
   `using auth emulator true at 127.0.0.1:9099`.

Wichtig dabei:

- `adb reverse` gilt **nur bis zum Trennen des Kabels, Neustart des Geräts oder von `adb`**. Danach beide Befehle
  erneut ausführen.
- Sind mehrere Geräte verbunden (Gerät **und** AVD), das Ziel mit `-s <Seriennummer>` angeben:
  `adb -s <Seriennummer> reverse tcp:9099 tcp:9099` (Seriennummern zeigt `adb devices`).
- Der AVD braucht mit `127.0.0.1` im Manifest dieselben `adb reverse`-Befehle, alternativ erreicht er den Rechner
  über `10.0.2.2`.

| Ausführungsumgebung            | Host im Manifest                      |
|--------------------------------|---------------------------------------|
| Android-Emulator (AVD)         | `10.0.2.2` (oder `adb reverse`)       |
| Echtes Gerät mit `adb reverse` | `127.0.0.1` (Standard im Repo)        |
| Echtes Gerät über WLAN/LAN     | IP-Adresse des Rechners (siehe unten) |

**Alternative ohne Kabel (WLAN):** `firebase_auth_emulator_host` im Debug-Manifest auf die IP des Rechners setzen,
in `firebase/firebase.json` bei `auth` und `firestore` `"host": "0.0.0.0"` eintragen, Gerät und Rechner ins selbe Netz
bringen und in der Windows-Firewall eingehende Verbindungen auf `9099` und `8080` erlauben. Die Emulatoren sind dann
im ganzen Netz erreichbar – nur in vertrauenswürdigen Netzen verwenden.
Weitere Hintergründe: [firebase/FIREBASE_AUTH_DEVICE_DEBUGGING.md](firebase/FIREBASE_AUTH_DEVICE_DEBUGGING.md).

### 3. Ersten Admin anlegen

Die App legt aus Sicherheitsgründen **keinen** Admin an. Neue Nutzer starten immer mit `role = MEMBER` und
`approved = false`, und Admins können ihre eigene Freigabe nicht ändern. Der erste Admin wird deshalb einmalig von
Hand eingetragen:

1. In der App registrieren und die Versammlung wählen. Dabei entsteht das Dokument
   `region/…/congregation/{id}/members/{uid}`.
2. In der Emulator-UI (`http://localhost:4000/firestore`) dieses Dokument öffnen und `approved` auf `true` sowie
   `role` auf `CONGREGATION_ADMIN` setzen.
3. In der App ab- und wieder anmelden. Ab jetzt können weitere Mitglieder in der Userverwaltung freigegeben werden.

Alternativ macht ein Dokument `admins/{uid}` (UID aus *Authentication* in der Emulator-UI) jemanden zum globalen Admin.

### Fehlersuche

| Symptom                                                                                         | Ursache / Lösung |
|-------------------------------------------------------------------------------------------------|------------------|
| `Failed to connect to /127.0.0.1:9099`                                                          | `adb reverse` fehlt oder ist verloren gegangen, oder der Emulator läuft nicht. |
| Login klappt, aber Listen bleiben leer / Firestore-Fehler                                       | `adb reverse tcp:8080 tcp:8080` fehlt oder der Firestore-Emulator läuft nicht. |
| „Login fehlgeschlagen“, Logcat: `The password is invalid or the user does not have a password`  | Der Emulator ist erreichbar, kennt die Kombination aber nicht (`INVALID_LOGIN_CREDENTIALS`). Konto unter `http://localhost:4000/auth` prüfen, neu registrieren oder Passwort dort neu setzen. Auch bei nicht existierendem Konto kommt diese Meldung. |
| Nutzer erscheint nicht in der Mitgliederliste                                                   | Das Mitgliedsdokument entsteht erst bei der ersten App-Anmeldung mit gewählter Versammlung. Ein nur in der Emulator-UI angelegtes Auth-Konto reicht nicht. |
| Konten oder Daten nach Neustart weg                                                             | Emulatoren ohne `--import` / `--export-on-exit` gestartet. |

## ▶️ Apps starten

```bash
# Android (Debug-APK)
./gradlew :androidApp:assembleDebug

# Desktop
./gradlew :desktopApp:run
./gradlew :desktopApp:hotRun --auto   # mit Hot Reload
```

**iOS:** Das Verzeichnis [`iosApp`](iosApp) in Xcode öffnen und von dort starten.

Unter Windows statt `./gradlew` einfach `gradlew.bat` verwenden.

### Release-APK signieren

`./gradlew :androidApp:assembleRelease` (bzw. `installRelease`) signiert mit dem eigenen Keystore, wenn im Projekt-Root eine `keystore.properties` liegt. Fehlt sie (z. B. in der CI), wird mit dem Debug-Key von Android Studio signiert.

**1. Keystore erzeugen** (einmalig; außerhalb des Repos und außerhalb von OneDrive ablegen, z. B. in `~/keys`):

```bash
keytool -genkeypair -v -keystore ~/keys/congregation-planer-release.jks -storetype PKCS12 \
  -alias congregation-planer -keyalg RSA -keysize 4096 -validity 10000
```

`keytool` liegt in Android Studio unter `jbr/bin`. Es fragt nach dem Passwort und nach Name, Organisation und Land für das Zertifikat. Bei PKCS12 ist das Schlüsselpasswort dasselbe wie das Keystore-Passwort.

**2. `keystore.properties` im Projekt-Root anlegen:**

```properties
storeFile=C:/Users/<name>/keys/congregation-planer-release.jks
storePassword=<Keystore-Passwort>
keyAlias=congregation-planer
keyPassword=<Keystore-Passwort>
```

- `storeFile`: absoluter Pfad oder Pfad relativ zum Projekt-Root. Unter Windows `/` statt `\` verwenden, denn `\` ist in Properties-Dateien ein Escape-Zeichen.
- `keyAlias`: der Wert von `-alias` aus Schritt 1. Vorhandene Aliase zeigt `keytool -list -keystore <datei>`.
- Keine Anführungszeichen und keine Leerzeichen um `=`.

**3. Prüfen:** Gradle-Sync, dann `assembleRelease`. `apksigner verify --print-certs androidApp/build/outputs/apk/release/androidApp-release.apk` (aus `Android/Sdk/build-tools/<version>`) muss den eigenen Namen statt `CN=Android Debug` zeigen.

**4. Fingerabdrücke in Firebase eintragen:** Ohne diesen Schritt schlägt die Google-Anmeldung in der Release-App fehl. Die SHA-1- und SHA-256-Werte aus der `apksigner`-Ausgabe in der Firebase-Konsole unter Projekteinstellungen → Android-App → „Fingerabdruck hinzufügen“ eintragen. Den Debug-Fingerabdruck dabei behalten.

| Meldung | Ursache |
|---|---|
| `Keystore file … not found` | Pfad in `storeFile` falsch oder mit `\` geschrieben |
| `Keystore was tampered with, or password was incorrect` | `storePassword` falsch |
| `No key with alias … found` | `keyAlias` passt nicht zum Keystore |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` beim Installieren | Die App auf dem Gerät ist mit einem anderen Schlüssel signiert: einmal deinstallieren |

**Wichtig:** `keystore.properties`, `*.jks` und `*.keystore` sind in `.gitignore` und kommen nie ins Repo. Keystore und Passwort gemeinsam sicher aufbewahren: Ohne sie lassen sich keine Updates der installierten App mehr ausliefern.

## 🧪 Tests & Qualität

```bash
./gradlew :shared:jvmTest                 # Desktop/JVM-Tests
./gradlew :shared:testAndroidHostTest     # Android-Host-Tests
./gradlew :shared:iosSimulatorArm64Test   # iOS-Simulator-Tests (macOS)
./gradlew :theming:jvmTest                # Theming-Tests

./gradlew :shared:jvmTest --tests "de.geosphere.congregationplaner.user.*"   # gefiltert

./gradlew check                           # alle Checks inkl. Detekt & ktlint
./gradlew koverMergedHtmlReport           # Coverage → build/reports/kover/merged/html/index.html
```

GitHub Actions bauen jeden Push und Pull Request (`ci.yml`) und führen zusätzlich SonarCloud- und CodeQL-Analysen aus.

## ☎️ Vorwahlverzeichnis

Telefonnummern werden nach der Ortsnetzkennzahl gruppiert (`formatPhoneNumber`). Die Liste der Vorwahlen stammt aus dem
[Vorwahlverzeichnis der Bundesnetzagentur](https://www.bundesnetzagentur.de/DE/Fachthemen/Telekommunikation/Nummerierung/ONRufnr/Einteilung_ONB/start.html)
(Datenlizenz Deutschland – Namensnennung – Version 4.0) und liegt erzeugt in `GermanAreaCodes.kt`; die Quellenangabe
steht in der App unter „Einstellungen“. Aktualisieren aus dem Repo-Root:

```bash
python scripts/update_german_area_codes.py
```

## 📥 Import aus dem alten Planungstool

Die Desktop-App übernimmt die Excel-Exporte des alten Tools (Einstellungen → „Import aus dem alten Planungstool“).
Auf Android und iOS gibt es keinen Import. Die Dateien enthalten personenbezogene Daten und gehören nie ins Repo.
Für den Import in die Online-Datenbank die Desktop-App mit `FIREBASE_USE_EMULATOR=false` starten (siehe
[Firebase-Konfiguration](#firebase-konfiguration)).

| Reihenfolge | Datei | Importiert | Wer darf |
|-------------|-------|------------|----------|
| 1 | `tblWochenereignis.xlsx` | Wochenereignisse | globaler Admin |
| 2 | `Export_tblVortaege.xlsx` | Vortragsliste | globaler Admin |
| 3 | `Export_Kreis-Versl-Redner-Vortraege.xlsx` | Kreise, Versammlungen, Redner mit Vorträgen | Vortragsplaner der Ziel-Versammlung |
| 4 | `Export_Vortragsplanung.xlsx` | Termine (die Vortragshistorie folgt daraus) | Vortragsplaner der Ziel-Versammlung |

Ablauf je Datei: wählen, Vorschau prüfen (anlegen / ändern / unverändert, Fehlerzeilen mit Zeilennummer), „Importieren“,
Bericht lesen. Vor der Bestätigung wird nichts geschrieben.

- Der Import geht über die normalen Speicher-Use-Cases; Berechtigung, Validierung und Firestore-Rules gelten unverändert.
  Fehlt die Berechtigung, bricht der Schritt sofort ab.
- Die Reihenfolge ist wichtig: Die Rednerliste prüft die Vortragsnummern gegen die Vortragsliste, die Planung ordnet
  Ereignisse (über den Namen), Vortragsliste und Redner zu.
- Wiederholbar: IDs stammen aus der Quelle, ein zweiter Lauf aktualisiert statt zu duplizieren. Bei der Planung werden nur
  leere Termine gefüllt; ein Termin mit Vortrag oder Redner bleibt unberührt. Die Uhrzeit kommt aus den
  Zusammenkunftszeiten der Versammlung.
- Probelauf zuerst gegen den lokalen Firebase-Emulator (siehe oben), dann gegen die echte Umgebung.

## 🏷️ Release erstellen

1. Auf dem aktuellen `master` einen signierten Tag setzen und pushen: `git tag -s v1.4.0 -m "1.4.0"` und `git push origin v1.4.0`.
2. Der Workflow „Release“ legt in Jira die Version `1.4.0` an, trägt sie bei allen Tickets seit dem vorigen Tag ein und gibt sie mit den Notizen als Beschreibung frei.
3. APK (`./gradlew :androidApp:assembleRelease`) und MSI (`./gradlew :desktopApp:packageMsi`) lokal auf dem Tag bauen; ohne Tag oder mit lokalen Änderungen bricht das MSI ab.
4. Die Änderungsliste als Text: `./gradlew :shared:releaseNotes` → `shared/build/release-notes/Aenderungen.md`.
5. Passen ältere Apps nicht mehr zur Datenbank: nach dem Verteilen unter „Globale Verwaltung → App-Version“ die Mindestversion erhöhen, erst dann Daten und Regeln ändern ([ADR-0056](docs/adr/0056-minimum-app-version-in-firestore.md)).

Einmalig nötig: In Jira muss das Feld „Lösungsversionen“ im Layout des Vorgangstyps Task stehen (Bereichseinstellungen → Vorgangstypen), und in GitHub müssen die Secrets `JIRA_BASE_URL`, `JIRA_EMAIL` und `JIRA_API_TOKEN` angelegt sein. Zum Abhaken: [Release-Checkliste](docs/release-checklist.md); ausführlich mit Dev-Version: [Anleitung](docs/build-versions.md); Hintergrund: [ADR-0048](docs/adr/0048-release-versions-from-git-tags.md).

## 🤝 Workflow & Konventionen

- **Branches:** `feature/CP-<nr>-<beschreibung>` für Tickets, `jdi/<beschreibung>` für kleine Änderungen
- **Commits:** `CP-<nr>: <gitmoji> <typ>: <beschreibung>`, z. B. `CP-9: ✨ feat: add, edit and delete congregations`
- **Dateiname = Klassenname**, keine Plattform-Suffixe wie `.android.kt`
- Abhängigkeiten und Versionen ausschließlich über `gradle/libs.versions.toml`
- Code in `commonMain` nutzt nur KMP-kompatible APIs (keine `java.*`- oder Android-Klassen)

## ©️ Urheberrecht

© 2026 Werner Schröter. Alle Rechte vorbehalten.

Der Quellcode ist öffentlich einsehbar, steht aber derzeit unter keiner Open-Source-Lizenz. Für eine Nutzung, Änderung
oder Weitergabe bitte vorher anfragen. Bibliotheken, Schriften und Daten von Dritten stehen unter ihren eigenen Lizenzen.

**English:** © 2026 Werner Schröter. All rights reserved.

The source code is publicly viewable but is currently not released under an open-source license. Please ask for permission
before using, modifying or redistributing it. Third-party libraries, fonts and data remain under their own licenses.
