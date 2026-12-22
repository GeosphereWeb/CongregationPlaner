# ADR-0053: Die App des Versammlungs-Admins löscht alte Benachrichtigungen

## Status
Accepted

## Context
Benachrichtigungen (ADR-0035) sind Dokumente in `…/congregation/{id}/notifications`, die nur angelegt und nie gelöscht wurden; sie sammeln sich unbegrenzt an. Die Geräte fragen nur „neu seit meinem letzten Stand“ ab, ältere Dokumente braucht nach wenigen Tagen niemand mehr. Die eingebaute Ablaufregel von Firestore (TTL) und zeitgesteuerte Cloud Functions brauchen beide ein Zahlungskonto (Blaze); die App soll kostenlos im Spark-Tarif bleiben. Ein geplanter GitHub-Actions-Lauf mit Admin-SDK wäre kostenlos, bräuchte aber einen Dienstkonto-Schlüssel mit Vollzugriff als Secret. Löschen soll nur der Versammlungs-Admin.

## Decision
- Aufbewahrt werden 30 Tage. Die Rules erlauben dem freigegebenen Versammlungs-Admin der eigenen Versammlung, nicht im Demomodus, Benachrichtigungen mit `createdAt < request.time - 30 Tage` abzufragen und zu löschen (`isOldNotification`). Für alle anderen bleibt es bei ADR-0035: niemand ändert oder löscht.
- `CleanUpOldNotificationsUseCase` prüft „freigegebener Admin, Versammlung gewählt, kein Demomodus“ und ruft `NotificationRepository.deleteCreatedBefore` mit der Grenze „jetzt minus 31 Tage“ auf. Der zusätzliche Tag gleicht eine falsch gehende Uhr des Geräts aus, damit die Abfrage die Rules immer erfüllt.
- Die Abfrage filtert nur `createdAt` unterhalb der Grenze und löscht höchstens 200 Dokumente je Aufruf in einem Schreibvorgang (Android: Batch, Desktop: `commit`); der Rest folgt beim nächsten Mal.
- Ausgelöst wird in `UserAccessViewModel`, einmal je angemeldetem Mitglied und Versammlung, also beim Start und bei der Anmeldung, auf Android und Desktop gleich. Ein Fehler wird ignoriert; der nächste Start versucht es wieder.

## Consequences
- Ohne einen Admin, der die App öffnet, wird in einer Versammlung nicht aufgeräumt. Der Android-Hintergrundabruf löscht nicht mit.
- Ein Gerät, das länger als 30 Tage keine Verbindung hatte, bekommt ältere Benachrichtigungen nicht mehr.
- Eine andere Aufbewahrungszeit ändert die Rules (`isOldNotification`) und `CleanUpOldNotificationsUseCase.RETENTION` gemeinsam.
