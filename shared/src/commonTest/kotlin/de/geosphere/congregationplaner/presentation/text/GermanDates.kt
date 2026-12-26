package de.geosphere.congregationplaner.presentation.text

internal val germanDates = DateTexts(
    weekdays = listOf("Montag", "Dienstag", "Mittwoch", "Donnerstag", "Freitag", "Samstag", "Sonntag"),
    weekdaysShort = listOf("Mo", "Di", "Mi", "Do", "Fr", "Sa", "So"),
    months = listOf(
        "Januar", "Februar", "März", "April", "Mai", "Juni", "Juli", "August", "September", "Oktober", "November",
        "Dezember",
    ),
    dayMonthPattern = "%1\$s. %2\$s",
    dayRangePattern = "%1\$s.–%2\$s. %3\$s",
)
