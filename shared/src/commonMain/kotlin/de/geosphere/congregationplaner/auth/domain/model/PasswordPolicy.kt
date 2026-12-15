package de.geosphere.congregationplaner.auth.domain.model

/** A rule of the [PasswordPolicy]. */
enum class PasswordRequirement { MIN_LENGTH, MAX_LENGTH, LOWERCASE, UPPERCASE, NUMERIC, NON_ALPHANUMERIC }

/** Result of [PasswordPolicy.check]: the rules a password misses and how many characters it is short. */
data class PasswordCheck(val missing: Set<PasswordRequirement>, val charactersMissing: Int) {
    val isStrong: Boolean get() = missing.isEmpty()
}

/**
 * The password policy of the Firebase project. The values must match Firebase console › Authentication › Settings ›
 * Password policy (mode "notify", so nothing is blocked; ADR-0049).
 */
object PasswordPolicy {
    // shortcut: the policy is duplicated from the console; fetch it at runtime if it starts changing often.
    const val MIN_LENGTH = 10
    const val MAX_LENGTH = 4096

    /** The only characters Firebase counts as non-alphanumeric. */
    const val NON_ALPHANUMERIC = "^$*.[]{}()?\"!@#%&/\\,><':;|_~`-"

    fun check(password: String): PasswordCheck {
        val missing = buildSet {
            if (password.length < MIN_LENGTH) add(PasswordRequirement.MIN_LENGTH)
            if (password.length > MAX_LENGTH) add(PasswordRequirement.MAX_LENGTH)
            if (password.none { it.isLowerCase() }) add(PasswordRequirement.LOWERCASE)
            if (password.none { it.isUpperCase() }) add(PasswordRequirement.UPPERCASE)
            if (password.none { it.isDigit() }) add(PasswordRequirement.NUMERIC)
            if (password.none { it in NON_ALPHANUMERIC }) add(PasswordRequirement.NON_ALPHANUMERIC)
        }
        return PasswordCheck(missing, (MIN_LENGTH - password.length).coerceAtLeast(0))
    }
}
