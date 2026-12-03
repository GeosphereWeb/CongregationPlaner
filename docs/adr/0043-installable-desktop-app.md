# ADR-0043: Installierbare Desktop-App: Laufzeitmodule, Zugangsdaten im Paket, Firestore folgt der Anmeldung

## Status
Accepted

## Context
Die per MSI installierte Desktop-App war nicht nutzbar (CP-223):

- Die von jlink abgespeckte Java-Laufzeit enthielt `java.net.http` (REST-Client) und `java.sql` (SQLite-Zwischenspeicher des firebase-java-sdk, ADR-0042) nicht; die App brach beim Start ab.
- Projekt-ID und Web-API-Schlüssel kamen nur aus einer `.env` im Start- oder Projektordner. Die installierte App startet aus ihrem Installationsordner und findet keine.
- Ohne `FIREBASE_USE_EMULATOR` ging die Anmeldung online (keine Auth-Emulator-Variablen), Firestore aber an den lokalen Emulator (ADR-0021). Die installierte App meldete sich also online an und fragte mit diesem Token den Emulator ab: HTTP 403.

## Decision
- `nativeDistributions` nennt die Laufzeitmodule ausdrücklich (Vorschlag von `suggestRuntimeModules`).
- Der Build liest `FIREBASE_PROJECT_ID` und `FIREBASE_WEB_API_KEY` aus der Umgebung oder der `.env` des Projekts und gibt sie der App als `firebase.projectId` und `firebase.webApiKey` mit (`jvmArgs`). Die Werte stehen nie im Repository; Emulator-Einstellungen werden bewusst nicht übernommen.
- Ersetzt den zweiten Punkt von ADR-0021: Ohne Schalter nutzt Firestore den Emulator nur, wenn ein Firestore-Emulator-Host gesetzt ist oder die Anmeldung den Emulator nutzt (`firestoreEmulatorEnabled`). Ohne jede Emulator-Einstellung gehen Anmeldung und Firestore gemeinsam online. Der Schalter hat weiter Vorrang.

## Consequences
- Ein Entwickler mit eindeutiger Emulator-Einstellung (Schalter, Firestore- oder Auth-Emulator-Host) merkt nichts. Wer gar nichts setzt, landet online statt bei einer nicht funktionierenden Mischung; das schützt die Online-Datenbank weniger als bisher, die Firestore-Rules gelten aber unverändert mit dem Konto des Nutzers.
- Ein MSI, gebaut ohne die beiden Werte, startet, kann sich aber nicht anmelden.
- Neue Bibliotheken, die weitere JDK-Module brauchen, fallen erst im Paket auf: nach Abhängigkeitsänderungen `suggestRuntimeModules` und `runDistributable` prüfen.
