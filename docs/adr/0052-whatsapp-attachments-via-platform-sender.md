# ADR-0052: Kalenderdatei als WhatsApp-Anhang über einen Plattform-Sender

## Status
Accepted

## Context
Der Redner soll den Vortragstermin mit einem Tipp in seinen Kalender übernehmen können. WhatsApp öffnet die App bisher über `wa.me`-Links, die nur Text tragen. Erwogen wurden ein Google-Kalender-Link im Text (nur Google), eine `.ics` auf einem Server (Firebase-Speicher kostet Geld, gegen „ohne Server und Kosten“) und eine echte `.ics`-Datei als Anhang. Gewählt wurde der Anhang, weil er mit jedem Kalender funktioniert.

## Decision
- `BuildTalkCalendarFileUseCase` baut die `.ics` (RFC 5545) rein in `commonMain`: Titel mit Versammlungsname, Vortrag als Beschreibung, 30 Minuten, Erinnerung einen Tag vorher, Saaladresse (`CongregationMetadata.hallAddress`) als Ort und eine UID je Versammlung und Termin. Ob eine Vorlage die Datei anhängt, steht an der Vorlage (`MessageTemplate.attachCalendar`).
- Der Versand läuft über `WhatsAppAttachmentSender` (`expect fun createWhatsAppAttachmentSender()`), `sendWhatsApp` entscheidet: ohne Datei der `wa.me`-Link wie bisher, mit Datei der Sender. Gelingt das nicht, öffnet der Link wenigstens den Text.
- Android: `ACTION_SEND` mit Text und Datei (FileProvider aus dem Cache), zuerst über das inoffizielle Extra `jid` direkt in den Chat (WhatsApp, dann WhatsApp Business), sonst der Teilen-Dialog des Systems. WhatsApp zeigt bei einem Dokument den mitgegebenen Text nicht an (CP-280); er liegt deshalb zusätzlich in der Zwischenablage, und eine Systemmeldung sagt, dass er im Chat einzufügen ist.
- Desktop: WhatsApp Desktop nimmt keine Datei von außen an. Die Datei kommt deshalb als Datei in die Zwischenablage, der Link öffnet den Chat, und ein Hinweis sagt „mit Strg+V einfügen“. iOS schickt vorerst nur den Text.

## Consequences
- Das Extra `jid` ist nicht offiziell. Übergeht WhatsApp es nach einem Update, landet der Nutzer in der Chatliste oder ohne Anhang; die App erkennt das nicht.
- Mit Kalenderdatei gibt es einen Handgriff mehr: am Handy den Text einfügen, am Desktop die Datei (Strg+V). Am Desktop bleibt die Datei im Temp-Ordner liegen.
- Inhalt und Dauer des Termins sind fest. Eine bearbeitbare Kalendervorlage käme bei Bedarf über dieselben Platzhalter dazu.
