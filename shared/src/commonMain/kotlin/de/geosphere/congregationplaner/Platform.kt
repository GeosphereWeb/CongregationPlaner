package de.geosphere.congregationplaner

/**
 * Represents a specific runtime platform (e.g. Android, iOS, JVM).
 */
interface Platform {
    /**
     * The display name of the platform including the version.
     */
    val name: String

    /**
     * States whether this is a desktop platform.
     */
    val isDesktop: Boolean
}

/**
 * Creates an instance of the current [Platform].
 *
 * @return The platform-specific implementation.
 */
expect fun getPlatform(): Platform

/**
 * A central helper to query platform properties.
 */
object HostPlatform {
    /**
     * The instance of the current platform. Initialized on first access.
     */
    val current: Platform by lazy { getPlatform() }

    /**
     * Shorthand to check whether the app runs on a desktop.
     */
    val isDesktop: Boolean get() = current.isDesktop
}
