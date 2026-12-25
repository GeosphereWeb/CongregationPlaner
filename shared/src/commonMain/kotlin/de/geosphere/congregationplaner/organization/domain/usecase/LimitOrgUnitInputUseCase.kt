package de.geosphere.congregationplaner.organization.domain.usecase

import de.geosphere.congregationplaner.organization.domain.model.OrgUnit
import dev.zacsweers.metro.Inject

/** The inputs of a unit: the ID stays that of [original] (it is a path segment), names cut to the allowed length. */
@Inject
class LimitOrgUnitInputUseCase {
    operator fun invoke(unit: OrgUnit, original: OrgUnit): OrgUnit = unit.copy(
        id = original.id,
        name = unit.name.take(OrgUnit.MAX_NAME_LENGTH),
        overseerName = unit.overseerName.take(OrgUnit.MAX_NAME_LENGTH),
    )
}
