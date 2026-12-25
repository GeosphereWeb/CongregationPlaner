package de.geosphere.congregationplaner.talk.data

import de.geosphere.congregationplaner.talk.domain.model.ContactAttempt
import de.geosphere.congregationplaner.talk.domain.model.ContactKind
import de.geosphere.congregationplaner.talk.domain.model.ContactResult
import kotlinx.datetime.LocalDate

/** A contact attempt from the Firestore fields; invalid entries are skipped (`null`). */
internal fun contactAttemptOrNull(date: String?, kind: String?, result: String?, note: String?): ContactAttempt? =
    runCatching {
        ContactAttempt(
            LocalDate.parse(date.orEmpty()),
            ContactKind.valueOf(kind.orEmpty()),
            ContactResult.valueOf(result.orEmpty()),
            note,
        )
    }.getOrNull()
