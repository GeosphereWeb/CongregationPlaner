# ADR-0049: Passwort-Richtlinie fest in der App, nur als Hinweis

## Status
Accepted

## Context
Passwörter sollen sicher werden, und Nutzer sollen beim Tippen sehen, was einem Passwort noch fehlt. Firebase bietet eine Passwort-Richtlinie (Länge, Zeichenarten) mit den Modi „Require“ und „Notify“. Die Android-Bibliothek liefert weder die Richtlinie noch die fehlenden Kriterien, und Firebases eigene Meldungen kommen erst nach dem Absenden.

## Decision
- In Firebase gilt die Richtlinie im Modus „Notify“ ohne erzwungenes Upgrade: mindestens 10, höchstens 4096 Zeichen, Groß- und Kleinbuchstabe, Ziffer und Sonderzeichen (nur die Zeichen, die Firebase zählt).
- Dieselben Werte stehen fest in `PasswordPolicy` (`auth/domain/model`). Eine reine Prüffunktion liefert die fehlenden Kriterien. Die App zeigt daraus eine Checkliste beim Registrieren, Festlegen und Ändern und nach einer Anmeldung mit schwachem Passwort einen Hinweis.
- Nichts wird blockiert, solange die Testumgebung läuft. Die Richtlinie wird nicht zur Laufzeit von Firebase geladen.

## Consequences
- Die Checkliste funktioniert offline und auf allen Plattformen gleich und ist mit Tests abgesichert.
- Wird die Richtlinie in der Konsole geändert, muss `PasswordPolicy` mitgeändert werden, sonst zeigt die App veraltete Regeln.
- Groß- und Kleinbuchstaben werden nach Unicode gezählt (Umlaute zählen). Firebase zählt womöglich nur ASCII; im Notify-Modus hat das keine Folgen.
- Schwache Passwörter bleiben möglich, bis die Richtlinie auf „Require“ umgestellt wird.
