package de.geosphere.congregationplaner.release.presentation

/** Callbacks of the form for the minimum app version. */
internal data class AppVersionActions(
    val onMinVersionChange: (String) -> Unit = {},
    val onDownloadUrlChange: (String) -> Unit = {},
    val onTestLink: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onConfirmSave: () -> Unit = {},
    val onDismissConfirm: () -> Unit = {},
    val onDismissError: () -> Unit = {},
)
