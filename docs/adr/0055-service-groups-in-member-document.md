# ADR-0055: Dienstgruppen als Liste, Zuordnung und Aufgabe im Mitgliedsdokument

## Status
Accepted

## Context
Die Versammlung ist in Dienstgruppen unterteilt, jede mit höchstens einem Gruppenleiter und beliebig vielen Helfern. Der Versammlungsadmin pflegt sie; Leiter und Helfer sollen die Mitglieder der eigenen Gruppe mit Kontaktdaten sehen, die Mitglieder anderer Gruppen aber nicht. Erwogen wurden:

1. Gruppenliste mit Namen; Zuordnung und Aufgabe stehen beim Mitglied.
2. Leiter und Helfer stehen im Gruppendokument. Es gäbe immer nur einen Leiter, aber die Verweise müssten beim Entfernen und Verknüpfen von Mitgliedern nachgezogen werden, und die Regeln bräuchten je gelesenem Mitglied einen Zugriff auf die Gruppe.
3. Nur ein Gruppenname beim Mitglied. Wenig Code, aber keine leeren Gruppen und fehleranfälliges Umbenennen.

## Decision
- Weg 1. `…/congregation/{id}/serviceGroups/{groupId}` enthält nur den Namen. Das Mitgliedsdokument trägt `serviceGroupId` und `serviceGroupRole` (`LEADER`, `ASSISTANT` oder `null`), beide Teil von `MemberProfile`; beim Verknüpfen mit einem Konto gehen sie mit über.
- Gruppenleiter können Älteste und Dienstamtgehilfen sein, Helfer alle getauften Brüder (`allowedServiceGroupRoles`). Die Aufgabe gilt nur in der bisherigen Gruppe: Wechselt ein Mitglied, vergibt der Admin sie neu, weil sie Lesezugriff auf die Gruppe gibt.
- `UpdateMemberProfileUseCase` und `CreateMemberWithoutAccountUseCase` prüfen die Zuordnung gegen die aktuellen Mitglieder und lehnen einen zweiten Leiter ab. Wechselt ein Familienoberhaupt in eine andere Gruppe, ziehen die Angehörigen aus der bisherigen oder aus keiner Gruppe mit und verlieren ihre Aufgabe. Wer neu zu einer Familie kommt und keine Gruppe hat, übernimmt die des Oberhaupts.
- Die Angehörigen werden vor dem Oberhaupt gespeichert, beim Löschen einer Gruppe die Mitglieder vor der Gruppe. Bricht der Vorgang ab, lässt er sich wiederholen.
- Regeln: Ein freigegebenes Mitglied mit Aufgabe liest die Mitglieder mit gleicher `serviceGroupId` und das eigene Gruppendokument. Die Regeln vergleichen das eigene mit dem gelesenen Mitgliedsdokument; die App fragt mit Gleichheitsfilter auf `serviceGroupId` ab. Schreiben darf nur der Versammlungsadmin außerhalb des Demomodus.
- „Meine Dienstgruppe“ unter „Versammlung“ zeigt die Gruppe nach Familien (ADR-0032), nur lesend. Ein Admin mit Aufgabe sieht den Bereich zusätzlich.

## Consequences
- Firestore gibt Dokumente nur ganz frei: Leiter und Helfer können das vollständige Mitgliedsdokument ihrer Gruppenmitglieder lesen, auch Angaben, die die Ansicht nicht zeigt (z. B. Rollen).
- „Höchstens ein Leiter“ und das Mitziehen der Familie sichert nur die App, nicht die Regeln. Speichern zwei Admins gleichzeitig, sind zwei Leiter möglich; das nächste Speichern eines der beiden meldet es.
- Entzieht der Admin Aufgabe oder Freigabe, endet der Lesezugriff sofort; die Ansicht leert sich.
- Steht das Familienoberhaupt in einer anderen Gruppe, erscheint das Mitglied in „Meine Dienstgruppe“ als Einzelperson.
