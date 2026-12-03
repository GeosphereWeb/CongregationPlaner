# ADR-0042: Desktop liest die Wochenendplanung über echte Listener (firebase-java-sdk)

## Status
Accepted (CP-217, ausgeweitet in CP-219)

## Context
Die Desktop-App liest Firestore über REST mit einem Zwischenspeicher (CP-214, ADR-0040). Änderungen anderer Nutzer erscheinen erst nach „Neu laden“, und jedes Neuladen liest ganze Sammlungen. Google bietet kein Client-SDK für die JVM; Android hat Listener mit Cache. Der inoffizielle Nachbau `dev.gitlive:firebase-java-sdk` (Apache-2.0, „alpha“) portiert das Android-SDK auf die JVM; ein Machbarkeitstest unter Windows lief gegen Emulator und Cloud (Anmeldung, Rules, Live-Änderungen in Millisekunden).

## Decision
- `firestore/DesktopLiveFirestore.kt` startet das SDK mit derselben Konfiguration wie REST (Projekt, Key, Emulator-Schalter). Die Anmeldung bleibt REST; das SDK meldet sich mit denselben Zugangsdaten zusätzlich an und mit „Abmelden“ ab.
- Zunächst liest nur die Wochenendplanung (`observeYear`, `observeAll`) live. Die SDK-Dokumente werden in das REST-Format übersetzt (`restFields`), damit die vorhandenen, getesteten Leser gelten. Schreiben bleibt REST.
- Seit CP-219 lesen alle Desktop-Abfragen live über `DesktopLiveSource`: Collections, Einzeldokumente und die beiden gefilterten Abfragen (`arrayContainsAny` für Ereignisse je Gruppe, `notNull` für Termine mit Wochenereignis). Jede Live-Abfrage entspricht genau der REST-Abfrage, die sie ersetzt, damit dieselben Rules greifen. Die Repositories bekommen die Quelle von ihrer Fabrik; ohne Quelle (Notschalter, Tests) lesen sie REST mit Zwischenspeicher.
- `FIREBASE_LIVE_LISTENERS=false` schaltet zurück auf REST mit Zwischenspeicher.

## Consequences
- Abhängigkeit von einer inoffiziellen Alpha-Bibliothek; bricht sie, bleibt der Schalter als Rückweg.
- Die Desktop-App wird rund 26 MB größer (vor allem SQLite mit Treibern für alle Betriebssysteme).
- Das SDK-JAR bringt alte androidx-Klassen mit; `androidx.savedstate` verdrängte die Version von Compose. `desktopApp` entfernt diese Kopie per Artefakt-Transformation; bei neuen SDK-Versionen ist auf weitere Überschneidungen zu achten. Das ungenutzte `firebase-admin` (gleichnamige Firebase-Klassen) ist entfernt.
- Zwei Anmeldungen je Desktop-Sitzung (REST und SDK); scheitert die SDK-Anmeldung, meldet die Wochenendplanung fehlende Rechte.
- Die Listener-Kette selbst ist nur lokal gegen den Emulator geprüft; die CI hat keinen Emulator für `jvmTest`.
