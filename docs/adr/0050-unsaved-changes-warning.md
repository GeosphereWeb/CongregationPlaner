# ADR-0050: Rückfrage bei ungespeicherten Änderungen über eine zentrale Wache

## Status
Accepted

## Context
Wer ein Formular verließ, ohne zu speichern, verlor seine Eingaben ohne Hinweis. Verlassen lässt sich ein Formular auf vielen Wegen: Zurück-Pfeil, System-Zurück, Esc, Tippen neben eine Seite, anderer Eintrag in der Liste, neuer Eintrag, Wechsel in einen anderen Bereich, Abmelden. Die Editoren kennen ihren Zustand schon (`isDirty`), aber kein Weg nach draußen fragte danach.

## Decision
- `UnsavedChangesState` (`uilib/ui/overlay`) ist die Wache der App. Sie liegt im `OverlayHost`, ist über `LocalUnsavedChanges` erreichbar und zeigt die Rückfrage als Leiste von unten: Speichern, Verwerfen (rot), Weiter bearbeiten.
- Formulare melden sich mit `rememberUnsavedForm(FormChanges(isDirty, canSave, onSave))` an, solange sie in der Komposition sind. `rememberFormLeave` meldet an und liefert zugleich das abgesicherte Verlassen.
- Abgesichert wird an wenigen zentralen Stellen: alle `AppNavigationActions` (`guardedBy`, in `App.kt`), System-Zurück in `rememberListDetailNavigation`, der Zurück-Pfeil der `DetailPane` und das Schließen einer `SidePage` mit `changes`. In den Bildschirmen selbst werden nur Eintragswechsel und „Neu“ eingewickelt.
- Speichern speichert und bleibt auf der Seite; das ursprüngliche Verlassen wird nicht nachgeholt. Verwerfen führt das Verlassen aus. Die eigenen Knöpfe „Verwerfen“, „Abbrechen“ oder „Schließen“ eines Formulars fragen nicht nach, weil sie schon die bewusste Entscheidung sind.
- Auswahlseiten ohne Eingabe (Redner, Vortrag, Datum, Uhrzeit, „Übernehmen“) fragen nicht nach.

## Consequences
- Neue Formulare müssen sich anmelden, sonst fehlt die Rückfrage. Neue Wege nach draußen laufen über `AppNavigationActions` oder `rememberLeave`.
- Die Regeln (wann gefragt wird, was die Knöpfe tun) sind ohne Compose testbar (`UnsavedChangesStateTest`, `GuardedNavigationActionsTest`).
- Ein neu angelegter, noch leerer Eintrag zählt in manchen Editoren schon als geändert (`isNew`). Dort fragt die App auch beim Verlassen ohne Eingabe nach.
- Nach „Speichern“ muss der Nutzer den Weg nach draußen erneut wählen. Das ist einfacher und vorhersehbarer, als ein Verlassen nach einem asynchronen Speichern nachzuholen.

## Nachtrag (CP-259)
Die Leiste hat keinen Speichern-Knopf mehr, nur noch **Weiter bearbeiten** und **Verwerfen**, in voller Breite untereinander. Nebeneinander war auf dem Handy zu wenig Platz, und gespeichert wird ohnehin mit dem Knopf im Formular, sobald die Leiste weg ist. Formulare melden deshalb nur noch `isDirty: Boolean` (statt `FormChanges`), und `UnsavedChangesState.save()` entfällt.
