package de.geosphere.congregationplaner.talk.domain.usecase

/** How many slots [CreateYearSlotsUseCase] created and how many already existed. */
data class YearSlotsResult(val created: Int, val alreadyExisting: Int)
