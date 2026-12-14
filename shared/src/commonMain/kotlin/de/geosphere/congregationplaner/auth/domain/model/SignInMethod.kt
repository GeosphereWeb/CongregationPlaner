package de.geosphere.congregationplaner.auth.domain.model

/** A way to sign in to the same account. */
enum class SignInMethod { PASSWORD, GOOGLE }

/** The sign-in methods linked to the signed-in account and whether this platform offers Google sign-in. */
data class SignInOptions(val linked: Set<SignInMethod>, val googleAvailable: Boolean)

/** Maps Firebase provider ids ("password", "google.com") to [SignInMethod]; other providers are ignored. */
fun signInMethodsOf(providerIds: Collection<String>): Set<SignInMethod> = providerIds.mapNotNull {
    when (it) {
        "password" -> SignInMethod.PASSWORD
        "google.com" -> SignInMethod.GOOGLE
        else -> null
    }
}.toSet()
