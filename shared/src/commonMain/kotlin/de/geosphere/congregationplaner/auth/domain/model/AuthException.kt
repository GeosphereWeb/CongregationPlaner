package de.geosphere.congregationplaner.auth.domain.model

/** Fehler bei Anmeldung und Registrierung; die Nachrichten werden direkt in der UI angezeigt. */
sealed class AuthException(message: String, cause: Throwable? = null) : Exception(message, cause) {
    class SignInFailed : AuthException("Login fehlgeschlagen. Bitte E-Mail und Passwort prüfen.")

    class RegistrationFailed : AuthException("Registrierung fehlgeschlagen. Bitte prüfe deine Eingaben.")

    class MissingName : AuthException("Bitte gib Vor- und Nachnamen ein.")

    class EmailMismatch : AuthException("Die E-Mail-Adressen stimmen nicht überein.")

    class PasswordMismatch : AuthException("Die Passwörter stimmen nicht überein.")

    class GoogleSignInFailed : AuthException("Google-Anmeldung fehlgeschlagen oder wurde abgebrochen.")

    class AccountExistsForEmail :
        AuthException(
            "Für diese E-Mail-Adresse gibt es schon ein Konto. Melde dich mit E-Mail und Passwort an und verknüpfe " +
                "Google unter Einstellungen › Anmeldung.",
        )

    class GoogleAccountInUse : AuthException("Dieses Google-Konto gehört schon zu einem anderen Konto der App.")

    class RecentLoginRequired : AuthException("Bitte melde dich ab und wieder an und versuche es dann erneut.")

    class WeakPassword : AuthException("Das Passwort ist zu kurz. Es braucht mindestens 6 Zeichen.")

    class EmailInUse : AuthException("Für diese E-Mail-Adresse gibt es schon ein anderes Konto.")

    class LinkFailed(cause: Throwable? = null) : AuthException("Verknüpfen fehlgeschlagen.", cause)

    class WrongCurrentPassword : AuthException("Das bisherige Passwort stimmt nicht.")

    class PasswordChangeFailed(cause: Throwable? = null) :
        AuthException("Das Passwort konnte nicht geändert werden.", cause)
}
