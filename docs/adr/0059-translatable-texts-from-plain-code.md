# ADR-0059: Übersetzbare Texte aus Kotlin-Logik

## Status
Accepted

## Context
Viele Texte entstehen außerhalb der Composables in reinen Funktionen (Startseite, später Fehlermeldungen). Diese
Funktionen sollen testbar bleiben und trotzdem der gewählten Sprache (ADR-0058) folgen.

## Decision
- Reine Funktionen liefern `UiText` (Ressource und Argumente) oder die Ressource selbst; erst die UI übersetzt
  (`UiText.resolve()`).
- Wochentags- und Monatsnamen liegen als String-Arrays in den Ressourcen. `DateTexts` setzt daraus Datumsangaben
  zusammen; Reihenfolge und Satzzeichen stehen als Muster in den Ressourcen.
- Ausgehende Texte (WhatsApp, Kalenderanhang, Aushang) bleiben Deutsch und nutzen beides nicht.

## Consequences
- Tests vergleichen Ressource und Argumente statt fertiger Sätze.
- Weitere Übersetzungspakete verwenden dasselbe Muster.
- Noch nicht übersetzte Bereiche, die eine Funktion mitnutzen, erhalten deutsche Vorgabewerte (`slotSpeakerLine`).
