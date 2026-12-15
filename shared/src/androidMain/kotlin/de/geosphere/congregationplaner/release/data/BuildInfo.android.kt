package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder

// The application sets this from FLAG_DEBUGGABLE (debug build = local emulator).
internal actual fun isDebugBuild(): Boolean = FirebaseAndroidContextHolder.useAuthEmulator
