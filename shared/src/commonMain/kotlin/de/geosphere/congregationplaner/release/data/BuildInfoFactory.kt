package de.geosphere.congregationplaner.release.data

import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.generated.AppReleaseInfo

/** True for the Android debug build (local emulator); such builds never show or store release notices. */
internal expect fun isDebugBuild(): Boolean

fun currentBuildInfo(): BuildInfo =
    BuildInfo(AppReleaseInfo.VERSION, AppReleaseInfo.IS_DEV, isDebugBuild(), AppReleaseInfo.RELEASES)
