package de.geosphere.congregationplaner.organization.domain.usecase

internal class MissingPermissionException : IllegalStateException("Missing permission to change the organization")
