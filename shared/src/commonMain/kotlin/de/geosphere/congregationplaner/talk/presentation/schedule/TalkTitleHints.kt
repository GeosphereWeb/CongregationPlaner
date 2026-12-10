package de.geosphere.congregationplaner.talk.presentation.schedule

/** Hinweis am Termin, wenn sein Vortrag am Tag des Termins keine gültige Titelvariante hat (ADR-0046). */
internal fun unavailableTalkHint(number: Int): String =
    "Nr. $number ist am Termintag nicht verfügbar; bitte prüfen, ob er gehalten werden kann."
