package de.geosphere.congregationplaner.talk.domain.model

/** Whom a new "request without day" should ask for which talk: an external speaker or a member. */
data class RequestTarget(val talkNumber: Int, val externalSpeakerId: String? = null, val memberId: String? = null)
