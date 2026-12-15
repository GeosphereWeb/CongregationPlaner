package de.geosphere.congregationplaner.presentation.navigation

import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.usecase.canKeepMessageTemplates

/** Die Reiter der Einstellungen. */
enum class SettingsTab(val label: String) {
    PROFILE("Mein Profil"),
    EMERGENCY_CONTACTS("Notfallkontakte"),
    MESSAGE_TEMPLATES("WhatsApp"),
    SIGN_IN("Anmeldung"),
    GENERAL("Allgemein"),
    ;

    /** Unsaved input of this tab is lost on a tab switch; the profile tabs share one view model and keep theirs. */
    val losesInputOnSwitch: Boolean get() = this == MESSAGE_TEMPLATES
}

/**
 * Die Reiter, die für [user] gelten: Das Profil pflegen Mitglieder mit eigenem Konto in einer Versammlung und globale
 * Admins; Notfallkontakte haben globale Admins nicht. „Anmeldung“ (Anmeldewege verknüpfen) gibt es für jedes eigene
 * Konto, „Allgemein“ (Import, Datenquellen) immer.
 */
fun settingsTabs(user: AppUser): List<SettingsTab> {
    val hasProfile = user.hasAccount && (user.congregation != null || user.isGlobalAdmin)
    return buildList {
        if (hasProfile) add(SettingsTab.PROFILE)
        if (hasProfile && !user.isGlobalAdmin) add(SettingsTab.EMERGENCY_CONTACTS)
        if (user.canKeepMessageTemplates) add(SettingsTab.MESSAGE_TEMPLATES)
        if (user.hasAccount) add(SettingsTab.SIGN_IN)
        add(SettingsTab.GENERAL)
    }
}
