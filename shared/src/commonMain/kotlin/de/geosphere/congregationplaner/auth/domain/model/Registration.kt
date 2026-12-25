package de.geosphere.congregationplaner.auth.domain.model

/** Inputs of a registration; e-mail and password are entered twice to check them. */
data class Registration(
    val email: String,
    val emailConfirmation: String,
    val password: String,
    val passwordConfirmation: String,
    val firstName: String,
    val lastName: String,
)
