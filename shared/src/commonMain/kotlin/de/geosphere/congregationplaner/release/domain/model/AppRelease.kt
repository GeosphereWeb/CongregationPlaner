package de.geosphere.congregationplaner.release.domain.model

/** One app release with its notes for users; `date == null` means not released yet (dev builds only). */
data class AppRelease(val version: String, val date: String?, val notes: List<ReleaseNote>)

data class ReleaseNote(val kind: ReleaseNoteKind, val text: String)

enum class ReleaseNoteKind { NEW, FIXED }
