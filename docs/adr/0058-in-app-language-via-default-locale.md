# ADR-0058: Sprachwahl über die Standard-Locale

## Status
Accepted

## Context

Die App soll unabhängig von der Gerätesprache auf Deutsch, Englisch oder Niederländisch laufen. Compose
Multiplatform hat dafür noch keine öffentliche API (CMP-4197); die Dokumentation beschreibt als Übergang, die
Standard-Locale der Plattform zu setzen.

## Decision

- Die Wahl (System, de, en, nl) wird je Gerät gespeichert, wie das Design.
- `ProvideAppLocale` an der App-Wurzel setzt die Standard-Locale (`expect`/`actual`) und gibt den Sprachcode über ein
  statisches CompositionLocal weiter. So wird alles neu gezeichnet, ohne gemerkten Zustand (Navigation) zu verlieren.
- Texte liegen in `composeResources/values` (Deutsch, Rückfall), `values-en` und `values-nl`.

## Consequences

- Sobald Compose eine eigene API bietet, ersetzt sie diese Lösung.
- Texte außerhalb der Composition (`getString`) und Systembausteine wie der Android-Datumsdialog folgen der Wahl
  nicht zwingend; beim Übersetzen dieser Bereiche zu prüfen.
- Bisher sind nur „Darstellung“ und „Sprache“ übersetzt.
