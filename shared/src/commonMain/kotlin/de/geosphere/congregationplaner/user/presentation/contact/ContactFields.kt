package de.geosphere.congregationplaner.user.presentation.contact

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.address
import congregationplaner.shared.generated.resources.address_hint
import congregationplaner.shared.generated.resources.city
import congregationplaner.shared.generated.resources.city_from_landline
import congregationplaner.shared.generated.resources.city_optional
import congregationplaner.shared.generated.resources.contact_number
import congregationplaner.shared.generated.resources.email_add
import congregationplaner.shared.generated.resources.email_number
import congregationplaner.shared.generated.resources.email_section
import congregationplaner.shared.generated.resources.email_section_hint
import congregationplaner.shared.generated.resources.emergency_add
import congregationplaner.shared.generated.resources.emergency_hint
import congregationplaner.shared.generated.resources.landline_optional
import congregationplaner.shared.generated.resources.mobile_optional
import congregationplaner.shared.generated.resources.name
import congregationplaner.shared.generated.resources.phone_add
import congregationplaner.shared.generated.resources.phone_number_label
import congregationplaner.shared.generated.resources.postal_code
import congregationplaner.shared.generated.resources.relation_optional
import congregationplaner.shared.generated.resources.remove
import congregationplaner.shared.generated.resources.remove_named
import congregationplaner.shared.generated.resources.street
import congregationplaner.shared.generated.resources.tab_emergency_contacts
import de.geosphere.congregationplaner.theming.NightColors
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.theming.ThemePreviews
import de.geosphere.congregationplaner.ui.button.SecondaryButton
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import org.jetbrains.compose.resources.stringResource

/**
 * Phone, e-mail addresses, address and emergency contacts of a member; shared by "my profile" and the congregation
 * admins' editor. The member, the admins and the planners of the congregation see the data (ADR-0016).
 */
@Composable
internal fun ContactFields(
    profile: MemberProfile,
    enabled: Boolean,
    onChange: (MemberProfile) -> Unit,
    showAddress: Boolean = true,
    showEmergencyContacts: Boolean = true,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        PhoneField(profile.mobilePhone, stringResource(Res.string.mobile_optional), smartphoneIcon, enabled, {
            onChange(profile.copy(mobilePhone = it))
        })
        PhoneField(profile.landlinePhone, stringResource(Res.string.landline_optional), callIcon, enabled, {
            onChange(profile.copy(landlinePhone = it))
        })

        SectionTitle(stringResource(Res.string.email_section), stringResource(Res.string.email_section_hint))
        profile.emailFields.forEachIndexed { index, email ->
            val emailLabel = stringResource(Res.string.email_number, index + 1)
            OutlinedTextField(
                value = email,
                onValueChange = { onChange(profile.withEmail(index, it)) },
                label = { Text(emailLabel) },
                leadingIcon = { Icon(mailIcon, contentDescription = null, tint = NightColors.OnBackgroundMuted) },
                // The first field always stays; only further ones can be removed.
                trailingIcon = if (index > 0) {
                    {
                        IconButton(onClick = { onChange(profile.withoutEmail(index)) }, enabled = enabled) {
                            Icon(closeIcon, contentDescription = stringResource(Res.string.remove_named, emailLabel))
                        }
                    }
                } else {
                    null
                },
                singleLine = true,
                enabled = enabled,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (profile.canAddEmail) {
            SecondaryButton(
                text = stringResource(Res.string.email_add),
                onClick = { onChange(profile.withAddedEmail()) },
                enabled = enabled,
                outlined = false,
            )
        }

        if (showAddress) AddressFields(profile, enabled, onChange)
        if (showEmergencyContacts) EmergencyContactFields(profile, enabled, onChange)
    }
}

@Composable
private fun AddressFields(profile: MemberProfile, enabled: Boolean, onChange: (MemberProfile) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(stringResource(Res.string.address), stringResource(Res.string.address_hint))
        ProfileField(profile.street, stringResource(Res.string.street), enabled, {
            onChange(profile.copy(street = it))
        })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileField(
                profile.postalCode,
                stringResource(Res.string.postal_code),
                enabled,
                { onChange(profile.copy(postalCode = it)) },
                KeyboardType.Number,
                Modifier.weight(1f),
            )
            ProfileField(
                profile.city,
                stringResource(Res.string.city),
                enabled,
                { onChange(profile.copy(city = it)) },
                modifier = Modifier.weight(2f),
            )
        }
    }
}

/** The emergency contacts of a member with adding and removing; in "my profile" a tab of its own. */
@Composable
internal fun EmergencyContactFields(profile: MemberProfile, enabled: Boolean, onChange: (MemberProfile) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SectionTitle(
            stringResource(Res.string.tab_emergency_contacts),
            stringResource(Res.string.emergency_hint, MemberProfile.MAX_EMERGENCY_CONTACTS),
        )
        profile.emergencyContacts.forEachIndexed { index, contact ->
            EmergencyContactCard(
                contact = contact,
                number = index + 1,
                enabled = enabled,
                onChange = { onChange(profile.withContact(index, it)) },
                onRemove = { onChange(profile.withoutContact(index)) },
            )
        }
        if (profile.canAddContact) {
            SecondaryButton(
                text = stringResource(Res.string.emergency_add),
                onClick = { onChange(profile.withAddedContact()) },
                enabled = enabled,
                height = 44.dp,
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String, hint: String) {
    Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall, color = NightColors.OnBackground)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = NightColors.OnBackgroundMuted)
    }
}

@Composable
private fun EmergencyContactCard(
    contact: EmergencyContact,
    number: Int,
    enabled: Boolean,
    onChange: (EmergencyContact) -> Unit,
    onRemove: () -> Unit,
) {
    val shape = RoundedCornerShape(8.dp)
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(NightColors.Surface, shape)
            .border(1.dp, NightColors.Border, shape)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(Res.string.contact_number, number),
                style = MaterialTheme.typography.labelLarge,
                color = NightColors.OnBackgroundBody,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(Res.string.remove),
                onClick = onRemove,
                enabled = enabled,
                outlined = false,
                contentColor = NightColors.Coral,
            )
        }
        ProfileField(contact.name, stringResource(Res.string.name), enabled, {
            onChange(contact.copy(name = it))
        })
        ProfileField(contact.relation, stringResource(Res.string.relation_optional), enabled, {
            onChange(contact.copy(relation = it))
        })
        contact.phones.forEachIndexed { index, phone ->
            PhoneField(
                value = phone,
                label = stringResource(Res.string.phone_number_label, index + 1),
                icon = phoneKindIcon(phone),
                enabled = enabled,
                onValueChange = { value -> onChange(contact.withPhone(index, value)) },
                onRemove = if (contact.canRemovePhone) {
                    { onChange(contact.withoutPhone(index)) }
                } else {
                    null
                },
            )
        }
        if (contact.canAddPhone) {
            SecondaryButton(
                text = stringResource(Res.string.phone_add),
                onClick = { onChange(contact.withAddedPhone()) },
                enabled = enabled,
                outlined = false,
            )
        }
        OutlinedTextField(
            value = contact.city,
            onValueChange = { onChange(contact.copy(city = it)) },
            label = { Text(stringResource(Res.string.city_optional)) },
            placeholder = contact.areaName?.let { suggestion -> { Text(suggestion) } },
            supportingText = if (contact.areaName != null && contact.city.isEmpty()) {
                { Text(stringResource(Res.string.city_from_landline)) }
            } else {
                null
            },
            singleLine = true,
            enabled = enabled,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** Phone field with a symbol in front; grouped while typing as it will be saved. */
@Composable
private fun PhoneField(
    value: String,
    label: String,
    icon: ImageVector,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        leadingIcon = { Icon(icon, contentDescription = null, tint = NightColors.OnBackgroundMuted) },
        trailingIcon = onRemove?.let { remove ->
            {
                IconButton(onClick = remove, enabled = enabled) {
                    Icon(
                        closeIcon,
                        contentDescription = stringResource(Res.string.remove_named, label),
                        tint = NightColors.OnBackgroundMuted,
                    )
                }
            }
        },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        visualTransformation = PhoneVisualTransformation,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
@Suppress("LongParameterList")
internal fun ProfileField(
    value: String,
    label: String,
    enabled: Boolean,
    onValueChange: (String) -> Unit,
    keyboardType: KeyboardType = KeyboardType.Text,
    modifier: Modifier = Modifier.fillMaxWidth(),
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        enabled = enabled,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        modifier = modifier,
    )
}

@ThemePreviews
@Composable
private fun ContactFieldsPreview() = PreviewThemeWrapper {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        ContactFields(
            profile = MemberProfile(
                mobilePhone = "0171 1234567",
                emails = listOf("max@example.org", "max@work.example"),
                street = "Hauptstraße 1",
                postalCode = "12345",
                city = "Musterstadt",
                emergencyContacts = listOf(
                    EmergencyContact("Erika Muster", "Ehefrau", listOf("0171 7654321")),
                    EmergencyContact("Karl Muster", "Bruder", listOf("030 1234567"), city = "Potsdam"),
                    EmergencyContact("Lara Muster", "Schwester", listOf("0201 123456")),
                ),
            ),
            enabled = true,
            onChange = {},
        )
        ContactFields(
            profile = MemberProfile(),
            enabled = false,
            onChange = {},
            showAddress = false,
            showEmergencyContacts = false,
        )
    }
}
