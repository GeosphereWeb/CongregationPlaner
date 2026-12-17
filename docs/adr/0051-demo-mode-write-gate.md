# ADR-0051: Demomodus über eine zentrale Schreibsperre und die Firestore-Regeln

## Status
Accepted

## Context
Ein Admin möchte jemandem die App zeigen und ihn gefahrlos damit spielen lassen. Das Mitglied soll alles sehen und bedienen, was seine Rollen erlauben, aber nichts in der Datenbank ändern. Die App schreibt an rund 70 Stellen in Firestore (Android-SDK und Desktop-REST). Erwogen wurden drei Wege: ehrliche Ablehnung mit Hinweis, Änderungen nur lokal anzeigen (täuschend echt) und eine eigene Demo-Versammlung mit Beispieldaten.

## Decision
- Das Mitglieds-Dokument trägt `demo: bool`, in der App `AppUser.isDemo`. Nur ein Versammlungs-Admin setzt es, nie für sich selbst und nur für Mitglieder mit Konto (`SetMemberDemoUseCase`).
- `DemoModeGate` (`commonMain/firestore`) ist ein prozessweiter Schalter. `UserAccessViewModel` schaltet ihn mit dem angemeldeten Mitglied: an, wenn es freigegeben und im Demomodus ist, sonst aus (auch beim Abmelden).
- Jeder Schreibzugriff prüft den Schalter, **bevor** er Firestore erreicht, und scheitert sonst mit `DemoModeException` („Demomodus: Änderungen werden nicht gespeichert.“):
  - Desktop: `FirestoreRestClient.request` für alle schreibenden Anfragen.
  - Android: `runFirestoreWrite` statt `runFirestoreCatching` für jede Schreibfunktion. `getOrCreateUser` prüft nur direkt vor dem Anlegen eines fehlenden Mitglieds, damit die Anmeldung weiter lesen kann. `AndroidWriteSitesTest` durchsucht `androidMain` und schlägt fehl, wenn ein Schreibaufruf die Sperre umgeht.
- Die Meldung erreicht den Nutzer über das bestehende `Result`-Muster und die vorhandenen Fehleranzeigen (`exception.message ?: fallback`). Formulare bleiben offen. Weil vor dem SDK abgelehnt wird, erscheint auf Android nichts kurz im Offline-Cache.
- Die Firestore-Regeln sind die harte Grenze: Jede Schreibregel unterhalb der Versammlung verlangt `!isDemoMember(…)`. Die Update-Regel der Mitglieder prüft das eigene Dokument über `resource.data` und Admins anderer Mitglieder über `isWritingCongregationAdmin`, damit große Profile unter der Grenze von 1000 Ausdrücken bleiben.
- Ein Band „Demomodus – Änderungen werden nicht gespeichert“ steht über jeder Seite.

## Consequences
- Neue Schreibwege auf Android müssen `runFirestoreWrite` nutzen; der Scan-Test erzwingt das. Neue REST-Schreibwege sind über `request` automatisch abgedeckt.
- Neue Fehleranzeigen sollten `exception.message` zeigen; eine Anzeige mit festem Text verschluckt den Hinweis.
- Ein Demo-Nutzer sieht nie das Ergebnis seiner Eingabe. Das ist gewollt (ehrlicher Hinweis statt Schein).
- Lokales (Design, Anrufen, WhatsApp, Handy-Kontakte, PDF-Aushang, lokale Benachrichtigungen) funktioniert weiter, weil es nicht in Firestore schreibt.
