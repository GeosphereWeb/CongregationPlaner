package de.geosphere.congregationplaner.auth.presentation

/** Callbacks of the sign-in; bundled so that the composables keep manageable signatures. */
data class LoginActions(
    val onFormChange: (LoginForm) -> Unit = {},
    val onToggleMode: () -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onGoogleClick: () -> Unit = {},
    val onGlobalAdminLogin: () -> Unit = {},
)
