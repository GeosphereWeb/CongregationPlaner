# Architecture Decision Records (ADRs)

This directory records architecturally significant decisions for CongregationPlaner, using a lightweight MADR-style format.

## When to write an ADR

Write an ADR whenever you make a decision that:

- Introduces a new architectural pattern or convention
- Chooses a non-obvious threshold, constant, or trade-off with lasting consequences
- Changes a module boundary or a core data flow
- Would be genuinely useful for someone joining the project later to understand *why*, not just *what*

Write the ADR in the same PR that introduces the decision.

## Format

Create a new file `docs/adr/000X-title-in-kebab-case.md` (sequential numbering, zero-padded to 4 digits, never reused or renumbered) using this template:

```markdown
# ADR-000X: <Title>

## Status
Accepted

## Context
<What forces or problem led to this decision>

## Decision
<What was decided>

## Consequences
<What becomes easier or harder as a result; trade-offs accepted>
```

## Keep it concise

An ADR is a short record, not a design doc:

- Keep each section (Context, Decision, Consequences) to 2-4 sentences or bullets.
- Do not paste code snippets or diffs. The code already lives in the PR and the source file; a copy here just goes stale. Name the file or function instead.
- Skip implementation detail such as lint/SonarQube rule IDs or step-by-step walkthroughs — that belongs in code comments or the PR description.
- List only real trade-offs in Consequences. Do not restate the Decision or introduce alternatives that Context never mentioned.

## Status values

- **Proposed** — under discussion, not yet final
- **Accepted** — the current, active decision
- **Superseded by ADR-000Y** — replaced by a newer decision; keep the original file, just update its status and link to the superseding ADR
- **Deprecated** — no longer relevant, but kept for historical context

## Numbering

Numbers are sequential and permanent. Never reuse or renumber an existing ADR, even after it is superseded or deprecated.

## Index

<!-- Add one line per ADR, newest last: - [ADR-0001: Title](0001-title.md) — Status -->

- [ADR-0001: Einladungslinks mit AES-GCM verschlüsseln](0001-encrypt-invite-links-with-aes-gcm.md) — Accepted
- [ADR-0002: Vortragsplanung – Datenmodell und Berechtigung](0002-talk-schedule-data-model-and-permission.md) — Accepted (teilweise ersetzt durch ADR-0013)
- [ADR-0003: Globale Vortragsliste mit Titel-Momentaufnahme im Termin](0003-global-talk-catalog.md) — Superseded by ADR-0034 (Speicherort)
- [ADR-0004: Lese-Berechtigung VIEW_MEMBERS für Mitgliederdaten](0004-view-members-permission.md) — Accepted (teilweise ersetzt durch ADR-0012, ADR-0013)
- [ADR-0005: Externe Redner je Versammlung ohne Verweis auf fremde Mitglieder](0005-external-speakers.md) — Superseded by ADR-0008
- [ADR-0006: Pflegeoberflächen als Liste/Detail mit sofortiger Listenaktualisierung](0006-list-detail-maintenance-screens.md) — Accepted
- [ADR-0007: Vortragshistorie je Versammlung als eigene Subcollection](0007-talk-history.md) — Superseded by ADR-0027
- [ADR-0008: Verzeichnis externer Redner mit eigener Hierarchie Kreis → Versammlung → Redner](0008-external-speaker-directory.md) — Accepted
- [ADR-0009: Vortragsplanung getrennt von der Rolle Versammlungsadmin](0009-separate-planning-from-congregation-admin.md) — Accepted (teilweise ersetzt durch ADR-0012, ADR-0013)
- [ADR-0010: Nachtblau-Design als Tokens in `theming` und Bausteine in `uilib`](0010-night-design-tokens-and-login-components.md) — Accepted (ergänzt durch ADR-0014)
- [ADR-0011: Admin-Namen sind vor der Freigabe lesbar](0011-admin-contacts-visible-before-approval.md) — Accepted (teilweise ersetzt durch ADR-0012, ADR-0013)
- [ADR-0012: Eine Liste gleichrangiger Rollen je Mitglied](0012-congregation-roles-list.md) — Accepted
- [ADR-0013: Der globale Admin hat keinen Einblick in Versammlungsdaten](0013-global-admin-without-congregation-data.md) — Accepted
- [ADR-0014: Nachtblau-Design als `MaterialTheme`](0014-night-design-as-material-theme.md) — Accepted (ergänzt durch ADR-0038)
- [ADR-0015: Adresse und Notfallkontakte in einem eigenen Dokument](0015-private-member-details-separate-document.md) — Superseded by ADR-0016
- [ADR-0016: Adresse und Notfallkontakte im Mitgliedsdokument](0016-contact-details-in-member-document.md) — Accepted
- [ADR-0017: Organisationsbaum in der App pflegen](0017-organization-tree-maintained-in-app.md) — Accepted
- [ADR-0024: Policies setzt der UseCase durch, die UI liest Rechte aus dem Zustand](0024-policy-enforcement-in-use-cases.md) — Accepted
- [ADR-0025: Zustandshalter je Teilaufgabe statt großer Bildschirm-ViewModels](0025-state-holders-for-screen-view-models.md) — Accepted
- [ADR-0026: Land als eigene Ebene zwischen Zweig und Kreis](0026-country-level-in-organization-tree.md) — Accepted
- [ADR-0027: Vortragshistorie aus den Terminen berechnen](0027-talk-history-derived-from-schedule.md) — Accepted
- [ADR-0028: Stichtage des Planungsassistenten pro Versammlung](0028-talk-planning-settings-per-congregation.md) — Accepted
- [ADR-0029: WhatsApp-Vorlagen in einem eigenen Einstellungs-Dokument des Mitglieds](0029-message-templates-in-member-settings-document.md) — Accepted
- [ADR-0030: Titelhistorie der Vortragsliste](0030-talk-title-history.md) — Superseded by ADR-0046
- [ADR-0031: Geschlecht statt Gruppe im Mitgliedsprofil](0031-gender-instead-of-member-category.md) — Accepted
- [ADR-0032: Familie als Felder im Mitgliedsdokument](0032-family-as-fields-in-member-document.md) — Accepted
- [ADR-0033: Besondere Ereignisse mit Sichtbarkeit je Gruppe](0033-special-events-visible-by-group.md) — Accepted
- [ADR-0034: Vortragsliste und Wochenereignisse je Land](0034-reference-data-per-country.md) — Accepted
- [ADR-0036: Ereignisarten je Versammlung mit Vorlage des Landes](0036-event-types-per-congregation.md) — Accepted
- [ADR-0037: Termine mit Wochenereignis auf der Startseite](0037-schedule-week-events-on-home.md) — Accepted
- [ADR-0038: Wählbares Design je Gerät](0038-selectable-theme-per-device.md) — Accepted
- [ADR-0039: Redneranfragen in eigener Sammlung, Termin verweist darauf](0039-speaker-requests-collection.md) — Accepted
- [ADR-0040: Bereichs-ViewModels enden mit dem Bereich, Desktop fragt sparsam ab](0040-scoped-view-models-and-desktop-polling.md) — Accepted
- [ADR-0041: Aushang der Vorträge als PDF mit eigenem Schreiber, Grafiken in Firestore](0041-talk-notice-pdf.md) — Accepted
- [ADR-0042: Desktop liest die Wochenendplanung über echte Listener (firebase-java-sdk)](0042-desktop-live-listeners-via-firebase-java-sdk.md) — Accepted (Testballon)
- [ADR-0043: Installierbare Desktop-App: Laufzeitmodule, Zugangsdaten im Paket, Firestore folgt der Anmeldung](0043-installable-desktop-app.md) — Accepted
- [ADR-0046: Titelvarianten mit Gültigkeit statt Schalter „Aktiv“](0046-talk-title-versions-with-validity.md) — Accepted
- [ADR-0047: Grabstein für gelöschte Versammlungen](0047-tombstone-for-deleted-congregations.md) — Accepted
- [ADR-0049: Passwort-Richtlinie fest in der App, nur als Hinweis](0049-password-policy-in-the-app.md) — Accepted
- [ADR-0050: Rückfrage bei ungespeicherten Änderungen über eine zentrale Wache](0050-unsaved-changes-warning.md) — Accepted (Nachtrag CP-259)
- [ADR-0053: Die App des Versammlungs-Admins löscht alte Benachrichtigungen](0053-admin-app-deletes-old-notifications.md) — Accepted
- [ADR-0054: Liste der verwendeten Bibliotheken wird beim Bauen erzeugt](0054-library-licenses-generated-at-build.md) — Accepted
- [ADR-0055: Dienstgruppen als Liste, Zuordnung und Aufgabe im Mitgliedsdokument](0055-service-groups-in-member-document.md) — Accepted
- [ADR-0056: Mindestversion der App in Firestore, Sperre in der App](0056-minimum-app-version-in-firestore.md) — Accepted
- [ADR-0057: Auswahl von Rednern und Vorträgen lädt Termine nur ab dem Stichtag](0057-planning-slots-limited-by-cutoff.md) — Accepted
- [ADR-0058: Sprachwahl über die Standard-Locale](0058-in-app-language-via-default-locale.md) — Accepted
- [ADR-0059: Übersetzbare Texte aus Kotlin-Logik](0059-translatable-texts-from-plain-code.md) — Accepted
- [ADR-0060: Abwesenheiten als eigene Sammlung der Versammlung](0060-absences-collection.md) — Accepted
