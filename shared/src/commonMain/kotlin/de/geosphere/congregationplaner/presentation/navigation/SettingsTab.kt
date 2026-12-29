package de.geosphere.congregationplaner.presentation.navigation

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.absence_tab
import congregationplaner.shared.generated.resources.tab_emergency_contacts
import congregationplaner.shared.generated.resources.tab_general
import congregationplaner.shared.generated.resources.tab_message_templates
import congregationplaner.shared.generated.resources.tab_profile
import congregationplaner.shared.generated.resources.tab_sign_in
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.usecase.canKeepMessageTemplates
import org.jetbrains.compose.resources.StringResource

/** The tabs of the settings. */
enum class SettingsTab(val label: StringResource) {
    PROFILE(Res.string.tab_profile),
    EMERGENCY_CONTACTS(Res.string.tab_emergency_contacts),
    ABSENCES(Res.string.absence_tab),
    MESSAGE_TEMPLATES(Res.string.tab_message_templates),
    SIGN_IN(Res.string.tab_sign_in),
    GENERAL(Res.string.tab_general),
    ;

    /** Unsaved input of this tab is lost on a tab switch; the profile tabs share one view model and keep theirs. */
    val losesInputOnSwitch: Boolean get() = this == MESSAGE_TEMPLATES || this == ABSENCES
}

/**
 * The tabs that apply to [user]: the profile is maintained by members with their own account in a congregation and by
 * global admins; global admins have no emergency contacts. "Anmeldung" (link sign-in methods) exists for every own
 * account, "Allgemein" (import, data sources) always.
 */
fun settingsTabs(user: AppUser): List<SettingsTab> {
    val hasProfile = user.hasAccount && (user.congregation != null || user.isGlobalAdmin)
    return buildList {
        if (hasProfile) add(SettingsTab.PROFILE)
        if (hasProfile && !user.isGlobalAdmin) add(SettingsTab.EMERGENCY_CONTACTS)
        // Only approved members may record absences; persons without account have no settings.
        val ownMember = user.hasAccount && user.isMember
        if (ownMember && user.approved && user.congregation != null) add(SettingsTab.ABSENCES)
        if (user.canKeepMessageTemplates) add(SettingsTab.MESSAGE_TEMPLATES)
        if (user.hasAccount) add(SettingsTab.SIGN_IN)
        add(SettingsTab.GENERAL)
    }
}
