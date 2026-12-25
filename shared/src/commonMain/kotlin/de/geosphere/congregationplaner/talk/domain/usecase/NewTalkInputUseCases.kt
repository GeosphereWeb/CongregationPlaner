package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkReferenceException
import dev.zacsweers.metro.Inject

/** The entered talk number: digits only, at most as many as [Talk.MAX_NUMBER] has. */
@Inject
class CleanTalkNumberInputUseCase {
    operator fun invoke(text: String): String = text.filter(Char::isDigit).take(Talk.MAX_NUMBER.toString().length)
}

/** A new talk needs a number that does not exist in [talks] yet; `null` if everything fits. */
@Inject
class CheckNewTalkNumberUseCase {
    operator fun invoke(number: Int?, talks: List<Talk>): TalkReferenceException? = when {
        number == null -> TalkReferenceException.MissingNumber()
        talks.any { it.number == number } -> TalkReferenceException.NumberTaken(number)
        else -> null
    }
}
