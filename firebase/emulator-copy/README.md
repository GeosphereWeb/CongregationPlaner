# Cloud-Daten in den Emulator kopieren

`copy.mjs` kopiert alle Firestore-Dokumente (mit Untercollections) und alle Auth-Konten des Cloud-Projekts `congregation-planer` in die **laufenden** lokalen Emulatoren. Die Konten behalten ihre UIDs, damit sie zu den Firestore-Daten passen.

Achtung: Das Skript **löscht vorher alle Daten im Emulator**. Mit `--data-dir` wird das Datenverzeichnis des Emulators vorher gesichert (`<data-dir>-backup-<Datum>`).

## TODO: Service-Account-Schlüssel einrichten (einmalig)

- [ ] [Firebase-Konsole](https://console.firebase.google.com/) → Projekt `congregation-planer` → Zahnrad → **Projekteinstellungen** → Tab **Dienstkonten**.
- [ ] **Neuen privaten Schlüssel generieren** → Bestätigen. Es wird eine Datei `congregation-planer-firebase-adminsdk-<id>.json` heruntergeladen.
- [ ] Die Datei **unverändert benannt** in das Schlüsselverzeichnis verschieben, Standard: `~/keys` (Windows: `C:\Users\<name>\keys`). Nicht in das Repo, nicht in OneDrive oder einen anderen synchronisierten Ordner, nicht in den Downloads liegen lassen.
- [ ] Der Schlüssel gibt vollen Admin-Zugriff auf das Cloud-Projekt: nicht weitergeben, nicht committen (die Dateinamen sind per `.gitignore` ausgeschlossen). Alte oder verlorene Schlüssel in der Google-Cloud-Konsole unter *IAM → Dienstkonten → Schlüssel* löschen.

### Wo das Skript den Schlüssel sucht

In dieser Reihenfolge, der erste Treffer gilt:

1. `--key <datei>`
2. Umgebungsvariable `GOOGLE_APPLICATION_CREDENTIALS` (Pfad zur Datei)
3. Verzeichnis aus `--key-dir <ordner>`
4. Verzeichnis aus der Umgebungsvariable `FIREBASE_KEY_DIR`
5. `~/keys`

In einem Verzeichnis nimmt das Skript die **neueste** Datei `congregation-planer-firebase-adminsdk-*.json`. Der gefundene Pfad steht in der Ausgabe.

Eigenes Verzeichnis dauerhaft vorgeben (PowerShell, gilt für neue Terminals):

```powershell
[Environment]::SetEnvironmentVariable('FIREBASE_KEY_DIR', 'D:\geheim\firebase', 'User')
```

Nur für die aktuelle Sitzung: `$env:FIREBASE_KEY_DIR = 'D:\geheim\firebase'` (Git Bash: `export FIREBASE_KEY_DIR=/d/geheim/firebase`).

## Aufruf

Voraussetzungen: Node.js ab 18, laufende Emulatoren (Firestore `127.0.0.1:8080`, Auth `127.0.0.1:9099`; andere Adressen über `FIRESTORE_EMULATOR_HOST` und `FIREBASE_AUTH_EMULATOR_HOST`).

```powershell
cd firebase/emulator-copy
npm install                      # einmalig
$env:EMULATOR_PASSWORD = '...'   # Passwort fuer alle E-Mail/Passwort-Konten im Emulator (mind. 6 Zeichen)
node copy.mjs --data-dir 'C:\Pfad\zum\emulator-data'
```

`--data-dir` (oder `EMULATOR_DATA_DIR`) ist das Verzeichnis, das der Emulator mit `--import`/`--export-on-exit` nutzt. Ohne Angabe gibt es keine Sicherung.

## Nur Firestore, ohne Schlüssel

`copy-firestore.mjs` kopiert alle Firestore-Dokumente (mit Untercollections) der Cloud 1:1 in den **laufenden** Firestore-Emulator. Es braucht keinen Service-Account-Schlüssel, sondern nutzt das Login der Firebase-CLI (`firebase login`, global installiertes `firebase-tools`). Auth-Konten kopiert es **nicht**: Die Konten im Auth-Emulator bleiben, wie sie sind.

Das Skript liest zuerst alles aus der Cloud und **löscht erst danach alle Firestore-Daten im Emulator**. Den alten Stand vorher sichern, im Ordner des Emulators:

```powershell
firebase emulators:export ./emulator-data-backup-<Datum> --project congregation-planer
```

Aufruf (ohne `npm install`; anderer Host über `FIRESTORE_EMULATOR_HOST`):

```powershell
node firebase/emulator-copy/copy-firestore.mjs
```

## Danach speichern

Der Emulator hält die Daten nur im Speicher. Damit sie den Neustart überleben:

- den Emulator im Fenster von `firebase emulators:start` mit **Strg+C** beenden und auf „Export complete“ warten (Fenster schließen speichert nicht), oder
- im laufenden Betrieb `firebase emulators:export <data-dir> --force` ausführen.

## Hinweise

- Passwörter: Die Hashes aus der Cloud kann der Emulator nicht prüfen, deshalb bekommen alle Passwort-Konten `EMULATOR_PASSWORD`. Google-Konten werden ohne Passwort übernommen.
- Kosten: Jedes Dokument zählt als Lesezugriff gegen das tägliche Gratis-Kontingent (50 000).
- Tests der Hilfsfunktionen: `node --test firebase/emulator-copy/lib.test.mjs` (ohne `npm install`, läuft in `.github/workflows/firestore-rules.yml`).
