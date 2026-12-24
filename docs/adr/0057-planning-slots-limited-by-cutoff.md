# ADR-0057: Auswahl von Rednern und Vorträgen lädt Termine nur ab dem Stichtag

## Status
Accepted

## Context
Die Auswahl in der Vortragsplanung lud die Termine aller Jahre, obwohl ein Termin vor dem Stichtag (ADR-0028) nie sperrt. Das kostet Ladezeit und Firestore-Kontingent und wächst mit jedem Jahr. Vollständig gebraucht werden die Termine für den Export.

## Decision
- `ObservePlanningSlotsUseCase` lädt die Termine ab dem früheren der beiden Stichtage und lädt neu, wenn er sich ändert.
- Fehlt einer der Stichtage, gibt es für seine Liste keine Grenze; dann werden alle Termine geladen.
- Der Export liest über `loadAll` immer alles vom Server. Vortragshistorie und Rednerverzeichnis zeigen die Vergangenheit und bleiben unbegrenzt.

## Consequences
- Für Einträge ohne geladenen Termin zeigt die Auswahl „seit … nicht eingeplant“ ohne Chip, weil „noch nie“ falsch sein könnte. Sie stehen gemeinsam oben und sind nicht mehr danach sortiert, wie lange sie her sind.
- Die Zahl im Chip („2×“) zählt nur die geladenen Termine.
