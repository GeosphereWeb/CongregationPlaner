# ADR-0045: Seiten von rechts und Leisten von unten statt Dialoge

## Status
Accepted

## Context
Dialoge sind auf dem Handy zu eng für Suchlisten, Formulare und Kalender, und der Material-Standardlook passt nicht zum Nachtdesign der App. Die Dialoge hängen an Zuständen in den Bereichs-ViewModels; diese sollen bleiben.

## Decision
- Auswahl, Formulare, Kalender und Termin-Editor nutzen `SidePage` (fährt von rechts herein; schmal ganzes Fenster, ab 600 dp eine Spalte von 420 dp rechts), Rückfragen und Meldungen `ConfirmBar` (fährt von unten herein, roter `DangerButton` bei gefährlichen Aktionen). Beide liegen in `uilib/ui/overlay`.
- Die Aufrufstelle des alten Dialogs bleibt; der Baustein meldet sich dort bei `OverlayHostState` an, und `OverlayHost` an der Wurzel von `App.kt` zeichnet alle offenen Overlays in der Reihenfolge des Öffnens über allem.
- Jede Aufrufstelle registriert ihren eigenen Zurück-Handler; die zuletzt geöffnete bekommt Zurück zuerst. Gesperrte Overlays (`enabled = false`) verbrauchen Zurück, ohne zu schließen.
- Keine Einträge in Navigation 3: Der Bereich darunter würde sonst beendet (ADR-0040).

## Consequences
- `ConfirmDialog` und `InfoDialog` entfallen; neue Rückfragen nutzen `ConfirmBar`, neue Auswahlen und Formulare `SidePage`.
- Seiten liegen auch über der Navigationsleiste; man wechselt nicht mit offener Seite den Bereich.
- Inhalte einer Seite scrollen selbst; Listen nutzen `weight(1f)` statt fester Höchsthöhen.
- CompositionLocals, die erst unterhalb der Aufrufstelle gesetzt werden, gelten im Inhalt nicht, weil er im Host gezeichnet wird.
