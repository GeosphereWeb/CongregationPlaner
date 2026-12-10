# ADR-0046: Titelvarianten mit Gültigkeit statt Schalter „Aktiv“

## Status
Accepted

## Context
Die Vortragsliste eines Landes (ADR-0034) kannte bisher einen ursprünglichen Titel, einen Schalter `active` und bis zu zehn Titeländerungen mit „gilt ab“ (ADR-0030). Der globale Admin soll die Liste als Excel-Datei exportieren, in Excel ändern und ergänzen und wieder importieren; die Datei dient auch als Sicherung. Dafür müssen Titeländerungen und das Zurückziehen eines Vortrags in der Datei stehen. Mit „Aktiv“ und einem abgelaufenen Zeitraum gäbe es zwei Wege, dasselbe zu sagen, die sich widersprechen können.

## Decision
- Ein Dokument `talkCatalog/{Nummer}` hat nur das Feld `versions`: 1 bis 10 Einträge `{title, validFrom?, validTo?}`, Daten als `yyyy-MM-dd`, beide Grenzen einschließlich, ein fehlendes Datum heißt offen. `title`, `active` und `titleChanges` entfallen.
- Ein Vortrag ist an einem Tag verfügbar, wenn eine Variante den Tag abdeckt. Der Titel an einem Tag ist der dieser Variante; liegt der Tag in keiner, der der zuletzt davor begonnenen (z. B. nach dem Rückzug), sonst der der frühesten.
- Varianten dürfen sich nicht überschneiden, Lücken sind erlaubt. Das prüft die App (`validateTalkVersions`) im Editor, beim Speichern und beim Import; die Rules prüfen nur die Form.
- Auswahl, Warnungen und Titel im Termin richten sich nach dem Datum des Termins, die Listen nach heute.
- Export und Import der Vortragsliste schreiben bzw. lesen eine Zeile je Variante (`Nummer`, `Titel`, `Gültig ab`, `Gültig bis`). Die Datei ist für jeden enthaltenen Vortrag maßgeblich; Vorträge, die in der Datei fehlen, bleiben unverändert.

## Consequences
- Einen Vortrag zurückzuziehen heißt, bei seiner letzten Variante „Gültig bis“ zu setzen; einen neuen Titel ab einem Tag einzuführen heißt, die alte Variante zu beenden und eine neue zu beginnen.
- Ein Export, der unverändert wieder importiert wird, ändert nichts.
- Gespeicherte Vorträge im alten Format werden nicht mehr gelesen (Testumgebung, keine Altdaten-Behandlung); sie müssen neu importiert werden.
- ADR-0030 ist damit abgelöst.
