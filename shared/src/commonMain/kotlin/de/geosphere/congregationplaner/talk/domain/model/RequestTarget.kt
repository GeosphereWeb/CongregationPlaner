package de.geosphere.congregationplaner.talk.domain.model

/** Wen eine neue „Anfrage ohne Tag“ zu welchem Vortrag anfragen soll: ein externer Redner oder ein Mitglied. */
data class RequestTarget(val talkNumber: Int, val externalSpeakerId: String? = null, val memberId: String? = null)
