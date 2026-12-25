package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Chairman
import de.geosphere.congregationplaner.talk.domain.model.Speaker

/** The members available in a slot as speaker and as chairman. */
data class TalkMembers(val speakers: List<Speaker>, val chairmen: List<Chairman>)
