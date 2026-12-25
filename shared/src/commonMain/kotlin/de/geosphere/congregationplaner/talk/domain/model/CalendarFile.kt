package de.geosphere.congregationplaner.talk.domain.model

/** A calendar file (iCalendar, `.ics`) to attach to a message: [fileName] and the finished [content]. */
data class CalendarFile(val fileName: String, val content: String)
