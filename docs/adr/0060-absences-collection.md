# ADR-0060: Abwesenheiten als eigene Sammlung der Versammlung

## Status
Accepted

## Context
Mitglieder sollen Tage eintragen können, an denen sie für Aufgaben nicht zur Verfügung stehen. Admins und Planer
pflegen sie auch für andere, auch für Personen ohne Konto. Wer selbst eingeteilt ist, darf sich nicht abwesend
eintragen. Die Planung braucht alle Abwesenheiten auf einmal, und weitere Aufgabenpläne sollen sie mitnutzen.

## Decision
- Eigene Sammlung `…/congregation/{id}/absences/{id}` mit `memberId`, `from` und `to`, kein Feld im
  Mitgliedsdokument: eine Abfrage für die ganze Versammlung, und die ohnehin großen Mitglieder-Regeln wachsen nicht.
- Einträge werden angelegt und gelöscht, nicht geändert. Ein Grund wird nicht gespeichert.
- Die Sperre („abwesend heißt nicht einteilbar“ und „eingeteilt heißt nicht abwesend melden“) liegt in den UseCases
  der App. Firestore-Regeln können nicht über andere Tage hinweg prüfen.
- Dafür darf jedes freigegebene Mitglied die Termine lesen, in denen es selbst Redner oder Vorsitzender ist. Admin,
  Vortrags- und Aufgabenplaner dürfen Termine mit eingeteilten Mitgliedern lesen.

## Consequences
- Die Sperre gilt nur in der App; ein direkter Zugriff auf Firestore könnte sie umgehen.
- Wer seine eigenen Termine lesen darf, kann technisch auch deren Notiz lesen.
- Die Prüfung beim Selbsteintrag braucht eine Verbindung. Die Prüfung beim Planen nutzt die geladenen Abwesenheiten
  und funktioniert auch ohne.
- Wird eine Zusage zurückgenommen oder ein früherer Redner wiederhergestellt, wird eine Abwesenheit nur angezeigt.
