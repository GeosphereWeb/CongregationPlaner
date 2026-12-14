# ADR-0047: Grabstein für gelöschte Versammlungen

## Status
Accepted

## Context
Ein globaler Admin löscht eine Versammlung mit ihrem Namensdokument. Firestore löscht Untersammlungen nicht mit; `members`, Termine und Benachrichtigungen bleiben liegen, und globale Admins dürfen Mitgliedsdokumente nicht löschen (ADR-0013). Die Versammlungs-ID wählt der Client, und der erste Admin einer neuen Versammlung wird nur über `!exists(congregation)` erkannt. Wer die ID einer gelöschten Versammlung kannte, konnte sie neu anlegen und Admin über die alten Mitgliederdaten werden (Security-Audit 2026-12-14, Befund F-fef27e4eba).

## Decision
- Der Löschbatch schreibt einen leeren Grabstein `circuit/{circuitId}/deletedCongregations/{congId}`; ohne ihn lehnen die Rules das Löschen ab.
- Eine Versammlung darf nicht angelegt werden, solange ihr Grabstein existiert. Grabsteine werden nur vom globalen Admin zusammen mit dem Löschen angelegt und sind weder lesbar noch änderbar oder löschbar.

## Consequences
- Die ID einer gelöschten Versammlung ist dauerhaft gesperrt; die App vergibt ohnehin zufällige IDs.
- Die verwaisten Untersammlungen bleiben liegen und belegen Speicher; ein Aufräumen bräuchte einen Server oder einen Admin-Zugang an der Konsole.
- Fremde erreichen die Restdaten nicht mehr. Frühere freigegebene Mitglieder behalten über die bekannte ID aber ihre Rechte darauf, weil die Rollenprüfungen der Rules nur das Mitgliedsdokument lesen und nicht prüfen, ob die Versammlung noch existiert. Eine zusätzliche Existenzprüfung kostete bei jeder Anfrage einen Lesezugriff und ist hier bewusst nicht eingebaut.
