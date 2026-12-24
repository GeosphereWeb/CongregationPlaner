# ADR-0056: Mindestversion der App in Firestore, Sperre in der App

## Status
Accepted

## Context
Ändern sich Datenmodell oder Regeln, passen bereits verteilte Apps nicht mehr zur Datenbank: Sie zeigen Berechtigungsfehler oder schreiben unvollständige Dokumente (zuletzt bei den Dienstgruppen, ADR-0055). Die Apps kommen als APK und MSI über einen Download-Ordner, nicht über einen Store; niemand kann sie aus der Ferne aktualisieren.

## Decision
- Das Dokument `appConfig/release` enthält `minVersion` (`X.Y.Z`) und `downloadUrl`. Es ist ohne Anmeldung lesbar, weil die Prüfung vor der Anmeldung steht; schreiben dürfen nur globale Admins, löschen niemand.
- `App()` beobachtet das Dokument laufend. Ist die eigene Nummer kleiner, zeigt sie nur noch „Update nötig“ mit dem Link, auch mitten in der Nutzung. `-dev`-Stände zählen mit ihrer Nummer; eine App ohne lesbare Nummer wird nie gesperrt.
- Der letzte Stand wird auf dem Gerät gemerkt und gilt, bis der Server antwortet. „Dokument fehlt“ zählt nur mit Bestätigung des Servers, weil die Listener offline jedes unbekannte Dokument als fehlend melden. Nach einem Fehler wird der Listener jede Minute neu gestartet.
- Gepflegt wird unter „Globale Verwaltung → App-Version“. Eine höhere Version als die der eigenen App wird abgelehnt, damit sich der Admin nicht selbst aussperrt; eine Erhöhung verlangt eine Rückfrage.
- Die Hintergrundabfrage auf Android prüft nur den gemerkten Stand, um das Firestore-Kontingent zu schonen.

## Alternatives
- Firebase Remote Config: üblich bei reinen Handy-Apps, für den Desktop wäre eine eigene Anbindung nötig; Eingaben in der Konsole prüft niemand.
- Eine Datei neben der APK: unzuverlässiger Abruf und keine Prüfung der Eingabe.

## Consequences
- Apps bis 0.5.1 kennen die Prüfung nicht und müssen einmal von Hand aktualisiert werden.
- Die Sperre schützt vor Versehen, nicht vor Absicht: Die Regeln kennen die App-Version nicht.
- Mindestversion und Download-Link sind öffentlich lesbar.
- Beim Sperren gehen nicht gespeicherte Eingaben verloren.
- Ein Handy, auf dem die App seit der Sperre nicht geöffnet wurde, zeigt weiter Benachrichtigungen, bis sie geöffnet wird.
- Reihenfolge bei Änderungen an der Datenbank: neue Version bereitstellen, selbst installieren, Mindestversion erhöhen, erst dann Daten und Regeln ändern.
