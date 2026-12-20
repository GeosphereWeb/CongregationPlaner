package de.geosphere.congregationplaner.talk.domain.model

/** Eine Kalenderdatei (iCalendar, `.ics`) zum Anhängen an eine Nachricht: [fileName] und der fertige [content]. */
data class CalendarFile(val fileName: String, val content: String)
