# Firestore-Rules-Test

Prüft `../firestore.rules` gegen den Firestore- und den Auth-Emulator mit echten, angemeldeten Test-Nutzern. Der Test findet Kompilierfehler der Rules (z. B. mehr als 10 `let`-Variablen pro Funktion, siehe CP-31) und prüft, dass die Rules erlauben, was sie erlauben sollen, und alles andere ablehnen.

## Voraussetzungen

- Node.js ab Version 18 (der Test nutzt das eingebaute `fetch`)
- Java (für den Firestore-Emulator)
- Firebase CLI: `npm install -g firebase-tools` (lädt beim ersten Lauf die Emulatoren)

## Aufruf

Aus dem Repo-Root, unter Windows in PowerShell oder Git Bash:

```
node firebase/rules-test/run.mjs
```

`run.mjs` kopiert `firestore.rules` in diesen Ordner (die Firebase CLI erlaubt keine Rules außerhalb des Projektordners; die Kopie ist per `.gitignore` ausgeschlossen), startet die Emulatoren und führt `rules_test.mjs` aus. Der Exit-Code ist `0`, wenn alle Prüfungen bestehen, sonst `1`; jede fehlgeschlagene Prüfung steht mit Namen und der Antwort des Emulators in der Ausgabe.

Der Test läuft auf eigenen Ports (Firestore 18080, Auth 19099, Hub 14400, Logging 14500, WebSocket 19150). Ein laufender Entwicklungs-Emulator (8080, 9099) stört nicht und bekommt keine Testdaten.

## Was geprüft wird

- **Termine** (`talkSchedule`): minimal, mit Mitglied als Redner und Vorsitzendem, externer Redner, Redner = Vorsitzender (abgelehnt), Mitglied und externer Redner zugleich (abgelehnt), unvollständige Redner- und Vorsitzenden-Felder, Vortrag mit und ohne Titel, Wochenereignis, ungültige Datums-IDs, unbekannte Felder, ungültige Uhrzeit, Lesen und Löschen durch Planer und Nutzer ohne Planerrolle.
- **Abwesenheiten** (`absences`, CP-304, ADR-0060): Freigegebene Mitglieder legen eigene an und löschen sie, Admin, Vortrags- und Aufgabenplaner für jedes Mitglied, nie im Demomodus; genau `memberId`, `from`, `to` mit `from <= to`, keine Änderung. Lesen die eigenen, alle nur Admins, Planer und Helfer. Am Termin lesen Mitglieder die Einteilungen mit sich selbst als Redner oder Vorsitzendem, Admins und Aufgabenplaner die mit eingeteilten Mitgliedern.
- **Redneranfragen** (`talkRequests`, CP-188, ADR-0039): Anlegen, Ändern und Löschen nur durch Planer, Lesen durch Planer und Helfer, nie durch Mitglieder ohne diese Rollen oder fremde Versammlungen; Anlagedatum, Notiz (≤ 500), Kontaktversuche als Liste (≤ 20, die Einträge prüft die App). Am Termin ist `requestId` Pflicht und nur mit Redner, ohne „Vortrag entfällt“ und ohne „Informiert“ erlaubt; ein Helfer markiert einen angefragten Termin nicht als informiert.
- **Verzeichnis externer Redner** (`externalCircuits`, `externalCongregations`, `visitingSpeakers`): Anlegen und Lesen durch Planer, Formfehler (leere Namen, fehlende Verweise, Vortragsliste, Handy-/Festnetznummer zu lang, Bewertung außerhalb 0 bis 5 oder fehlend, Zusatzfeld), Nutzer ohne Planerrolle, die alte Liste `externalSpeakers` ist nicht mehr beschreibbar.
- **Vortragshistorie**: keine eigene Collection mehr (aus den Terminen berechnet); `talkHistory` ist weder les- noch schreibbar.
- **Mitglieder lesen** (`members`): Vortrags- und Aufgabenplaner (ja), Mitglied ohne Rolle (nein), das eigene Mitglied, Planer dürfen nicht schreiben.
- **Dienstgruppen** (`serviceGroups`, `serviceGroupId`/`serviceGroupRole` in `members`, CP-285, ADR-0055): Freigegebene Gruppenleiter und Helfer lesen ihre eigene Gruppe und deren Mitglieder (Abfrage mit Gleichheitsfilter auf `serviceGroupId`), nicht fremde Gruppen, Mitglieder ohne Gruppe oder die ganze Liste; sie ändern nichts. Mitglieder ohne Aufgabe, nicht freigegebene Leiter und Leiter anderer Versammlungen sind abgelehnt, ebenso Selbsternennung und Registrierung mit Gruppe. Gruppen (Name 1 bis 40 Zeichen, keine Zusatzfelder) pflegt nur der Versammlungsadmin außerhalb des Demomodus. Das größte erlaubte Profil mit Familie, Gruppe und Aufgabe bleibt unter der Grenze von 1000 Ausdrücken.
- **Rollen** (`members`, ADR-0012): Admin ändert die eigene Rollenliste (Planerrollen ja, die eigene Admin-Rolle nie, die eigene Freigabe nie), vergibt und entzieht Rollen anderer, ungültige und doppelte Rollen, Selbstregistrierung nur mit `roles: []` und ohne die alten Felder. Die alten Felder `role` und `permissions` sind abgelehnt, und Dokumente im alten Format haben keine Rechte mehr (kein Rückfall).
- **Globaler Admin** (ADR-0013): kein Zugriff auf Mitglieder, Termine, Vortragshistorie und das Redner-Verzeichnis, Admin-Kontakte nur lesbar; er ändert den Namen einer Versammlung, aber nicht die Zeiten, legt Versammlungen an und löscht sie (nur zusammen mit einem Grabstein, danach ist die ID gesperrt, CP-242) und pflegt Kreise, Vortragsliste und Wochenereignisse. Ein globaler Admin mit Planerrolle plant über die Rolle.
- **Admin-Kontakte** (`adminContacts`): Vor- und Nachname der Admins sind für jedes Mitglied der Versammlung lesbar, auch ohne Freigabe; Mitglieder-Dokumente bleiben gesperrt. Schreiben nur durch Admins, nur für freigegebene Admins, mit passendem Namen und ohne Zusatzfelder; fremde Versammlungen und Nutzer ohne Mitgliedsdokument sind ausgeschlossen.
- **WhatsApp-Vorlagen** (`members/{uid}/settings/messageTemplates`): nur das Mitglied selbst liest und speichert eins bis zehn Vorlagen mit Name (bis 40 Zeichen) und Text (bis 1000 Zeichen), ohne Zusatzfelder; andere Einstellungs-Dokumente sind nicht erlaubt, ein Admin liest und ändert fremde Vorlagen nicht.
- **Benachrichtigungen** (`notifications`, ADR-0035): Planer und Helfer legen Meldungen der Kategorie `TALK_PLANNING` an Planer und Helfer an, nur mit Serverzeit und sich selbst als Absender; andere Empfänger, Kategorien, Felder und Absender sowie Mitglieder ohne Rolle, nicht freigegebene Helfer und fremde Versammlungen sind abgelehnt. Ändern ist niemandem erlaubt; löschen und per Zeitgrenze abfragen darf nur der Versammlungs-Admin (nicht im Demomodus) Benachrichtigungen, die älter als 30 Tage sind (CP-272), nicht junge, nicht in fremden Versammlungen, nicht Planer oder Mitglieder. Lesen: Abfrage der eigenen Gruppen und Rollen erlaubt, fremde abgelehnt. Mitteilungen (`ANNOUNCEMENT`, CP-165) nur mit der Rolle `NOTIFICATION_SENDER` (freigegeben, eigene Versammlung) an bekannte Gruppen und Rollen; Planer, Helfer und Admins ohne die Rolle sind abgelehnt.
- **Vortragsliste und Wochenereignisse** (`…/country/{id}/talkCatalog`, `…/weekEvents`, je Land): Lesen für angemeldete Nutzer, Schreiben und Löschen nur für globale Admins und nur in einem vorhandenen Land, Formvalidierung (Nummer 1 bis 9999 ohne führende Null, Namen, 1 bis 10 Titelvarianten mit Titel und optionalem `validFrom`/`validTo` als `yyyy-MM-dd`, keine alten Felder).
- **Aushang** (`settings/talkNotice`, `noticeImages`, CP-197, ADR-0041): Einstellungen nur durch Planer geschrieben, von Planern und Helfern gelesen, nie von Fremden; Titel (1 bis 120 Zeichen), bekanntes Farbset, Bild-ID nicht leer, keine Zusatzfelder, nicht löschbar. Grafiken: Anlegen und Umbenennen durch Planer, Name 1 bis 60 Zeichen, Bytes (nicht leer, genau 700 000 erlaubt, 700 001 zu groß), keine Zusatzfelder, Helfer dürfen nicht schreiben.

Außerdem geprüft: der Organisationsbaum, das Anlegen von Versammlungen (nur in einem existierenden Kreis, mit vollständigen Zeitfeldern, Namensdokument und erstem Admin), die Selbstregistrierung (nur in einer existierenden Versammlung, mit vollständigem Profil), Personen ohne Konto, das Löschen von Mitgliedern (ein Admin löscht nicht das eigene Dokument) und die Zeitfelder einer Versammlung. Globale Admins pflegen ihre Kontaktdaten im eigenen Admin-Dokument (`admins/{uid}`, fünf Felder, nur Ändern). Die Rules akzeptieren keine fehlenden Felder mehr: Mitglieds-, Termin- und Versammlungsdokumente müssen vollständig sein, wie sie die App schreibt.

## Neue Fälle ergänzen

In `rules_test.mjs` genügt eine Zeile pro Fall:

```js
await expect('Beschreibung des Falls', api('PATCH', 'pfad/dokument', fields({ feld: 'wert' }), planner.token), true);
```

`true` erwartet, dass die Rules den Zugriff erlauben (HTTP 200), `false`, dass sie ihn ablehnen (HTTP 403). Die Test-Nutzer (`admin`, `planner`, `viewer`, `plain`) und ihre Mitgliedsdokumente legt das Skript am Anfang mit dem Owner-Token an, der die Rules umgeht.

## Hinweis

Firestore erlaubt höchstens 10 `let`-Variablen pro Funktion in den Rules. Größere Validierungen deshalb in kleine Hilfsfunktionen aufteilen.

Der Test läuft in der CI (`.github/workflows/firestore-rules.yml`, bei jeder Änderung unter `firebase/`); vor dem Commit einer Änderung an `firestore.rules` lohnt sich trotzdem ein lokaler Lauf.
