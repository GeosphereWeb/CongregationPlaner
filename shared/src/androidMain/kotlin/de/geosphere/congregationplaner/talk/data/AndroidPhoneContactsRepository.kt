package de.geosphere.congregationplaner.talk.data

import android.Manifest
import android.content.ContentProviderOperation
import android.content.ContentResolver
import android.content.ContentUris
import android.content.ContentValues
import android.content.pm.PackageManager
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredName
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.RawContacts
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import de.geosphere.congregationplaner.auth.data.FirebaseAndroidContextHolder
import de.geosphere.congregationplaner.platform.awaitActivityResult
import de.geosphere.congregationplaner.problem.LocalProblem
import de.geosphere.congregationplaner.problem.LocalProblemException
import de.geosphere.congregationplaner.talk.domain.model.PHONE_CONTACT_GROUP
import de.geosphere.congregationplaner.talk.domain.model.PhoneContact
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactSaved
import de.geosphere.congregationplaner.talk.domain.model.PhoneContactsPermissionDenied
import de.geosphere.congregationplaner.talk.domain.repository.PhoneContactsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString

actual fun createPhoneContactsRepository(): PhoneContactsRepository = AndroidPhoneContactsRepository

private val CONTACT_PERMISSIONS = arrayOf(Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS)

/** The Android phone book (ContactsContract); asks for the contacts permission on first use. */
internal object AndroidPhoneContactsRepository : PhoneContactsRepository {
    override val isAvailable: Boolean get() = FirebaseAndroidContextHolder.activity is ComponentActivity

    override suspend fun save(contact: PhoneContact): Result<PhoneContactSaved> = runCatching {
        val activity = FirebaseAndroidContextHolder.activity as? ComponentActivity
            ?: throw LocalProblemException(LocalProblem.NEEDS_APP)
        val missing = CONTACT_PERMISSIONS.any { activity.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (missing) {
            val granted = activity.awaitActivityResult(
                "cp-contacts",
                ActivityResultContracts.RequestMultiplePermissions(),
                CONTACT_PERMISSIONS,
            )
            if (CONTACT_PERMISSIONS.any { granted[it] != true }) throw PhoneContactsPermissionDenied()
        }
        withContext(Dispatchers.IO) { ContactsWriter(activity.contentResolver).save(contact) }
    }
}

/**
 * The invisible row that links a contact to its speaker id (DATA1). DATA2–DATA5 keep the mobile, landline, email and
 * company the app wrote last, so an update replaces exactly those and leaves the user's own additions alone.
 * shortcut: Google does not sync rows of foreign mimetypes, so a contact restored from Google (e.g. on a new phone)
 * loses the link and saving the speaker again creates a second contact; the planned "sync all" can match by number.
 */
private const val SPEAKER_MIMETYPE = "vnd.android.cursor.item/vnd.de.geosphere.congregationplaner.speaker"
private const val GOOGLE_ACCOUNT_TYPE = "com.google"

private data class ContactAccount(val type: String?, val name: String?) {
    /** Selection for rows of this account; the phone storage has neither type nor name. */
    fun selection(typeColumn: String, nameColumn: String): Pair<String, Array<String>> =
        if (type == null || name == null) {
            "$typeColumn IS NULL AND $nameColumn IS NULL" to emptyArray()
        } else {
            "$typeColumn = ? AND $nameColumn = ?" to arrayOf(type, name)
        }
}

/** The values the app wrote last; `null` where it wrote nothing. */
private class WrittenValues(val mobile: String?, val landline: String?, val email: String?, val company: String?)

private class ExistingContact(val rawContactId: Long, val account: ContactAccount, val written: WrittenValues)

private class ContactsWriter(private val resolver: ContentResolver) {
    fun save(contact: PhoneContact): PhoneContactSaved {
        val existing = findExisting(contact.speakerId)
        val account = existing?.account ?: chooseAccount()
        val groupId = findOrCreateGroup(account)
        val operations = ArrayList<ContentProviderOperation>()
        if (existing == null) {
            operations += ContentProviderOperation.newInsert(RawContacts.CONTENT_URI)
                .withValue(RawContacts.ACCOUNT_TYPE, account.type)
                .withValue(RawContacts.ACCOUNT_NAME, account.name)
                .build()
        } else {
            operations += deleteAppRows(existing, groupId)
        }
        operations += appRows(contact, groupId, existing?.rawContactId)
        resolver.applyBatch(ContactsContract.AUTHORITY, operations)
        return if (existing == null) PhoneContactSaved.CREATED else PhoneContactSaved.UPDATED
    }

    /** The contact saved earlier for [speakerId]; contacts the user deleted in the meantime do not count. */
    private fun findExisting(speakerId: String): ExistingContact? {
        val links = resolver.query(
            Data.CONTENT_URI,
            arrayOf(Data.RAW_CONTACT_ID, Data.DATA2, Data.DATA3, Data.DATA4, Data.DATA5),
            "${Data.MIMETYPE} = ? AND ${Data.DATA1} = ?",
            arrayOf(SPEAKER_MIMETYPE, speakerId),
            null,
        )?.use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    fun text(column: String) = cursor.getString(cursor.getColumnIndexOrThrow(column))
                    val written = WrittenValues(text(Data.DATA2), text(Data.DATA3), text(Data.DATA4), text(Data.DATA5))
                    add(cursor.getLong(0) to written)
                }
            }
        }.orEmpty()
        return links.firstNotNullOfOrNull { (rawContactId, written) -> liveContact(rawContactId, written) }
    }

    private fun liveContact(rawContactId: Long, written: WrittenValues): ExistingContact? = resolver.query(
        ContentUris.withAppendedId(RawContacts.CONTENT_URI, rawContactId),
        arrayOf(RawContacts.ACCOUNT_TYPE, RawContacts.ACCOUNT_NAME, RawContacts.DELETED),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst() && cursor.getInt(2) == 0) {
            ExistingContact(rawContactId, ContactAccount(cursor.getString(0), cursor.getString(1)), written)
        } else {
            null
        }
    }

    /** The account that already has the group, else the first Google account, else the phone storage. */
    private fun chooseAccount(): ContactAccount = resolver.query(
        Groups.CONTENT_URI,
        arrayOf(Groups.ACCOUNT_TYPE, Groups.ACCOUNT_NAME),
        "${Groups.TITLE} = ? AND ${Groups.DELETED} = 0",
        arrayOf(PHONE_CONTACT_GROUP),
        null,
    )?.use { cursor -> if (cursor.moveToFirst()) ContactAccount(cursor.getString(0), cursor.getString(1)) else null }
        ?: resolver.query(
            RawContacts.CONTENT_URI,
            arrayOf(RawContacts.ACCOUNT_NAME),
            "${RawContacts.ACCOUNT_TYPE} = ? AND ${RawContacts.DELETED} = 0",
            arrayOf(GOOGLE_ACCOUNT_TYPE),
            null,
        )?.use { cursor ->
            if (cursor.moveToFirst()) ContactAccount(GOOGLE_ACCOUNT_TYPE, cursor.getString(0)) else null
        }
        ?: ContactAccount(null, null)

    private fun findOrCreateGroup(account: ContactAccount): Long {
        val (accountSelection, accountArgs) = account.selection(Groups.ACCOUNT_TYPE, Groups.ACCOUNT_NAME)
        val existing = resolver.query(
            Groups.CONTENT_URI,
            arrayOf(Groups._ID),
            "${Groups.TITLE} = ? AND ${Groups.DELETED} = 0 AND $accountSelection",
            (listOf(PHONE_CONTACT_GROUP) + accountArgs).toTypedArray(),
            null,
        )?.use { cursor -> if (cursor.moveToFirst()) cursor.getLong(0) else null }
        if (existing != null) return existing
        val values = ContentValues().apply {
            put(Groups.TITLE, PHONE_CONTACT_GROUP)
            put(Groups.ACCOUNT_TYPE, account.type)
            put(Groups.ACCOUNT_NAME, account.name)
            put(Groups.GROUP_VISIBLE, 1)
        }
        val uri = resolver.insert(Groups.CONTENT_URI, values) ?: throw LocalProblemException(LocalProblem.GROUP_FAILED)
        return ContentUris.parseId(uri)
    }

    /** Removes only the rows this app wrote last, so the user's own additions (more numbers, a job title) stay. */
    private fun deleteAppRows(existing: ExistingContact, groupId: Long): List<ContentProviderOperation> {
        val id = existing.rawContactId.toString()
        val written = existing.written
        val ofContact = "${Data.RAW_CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?"
        fun delete(selection: String, args: List<String>) = ContentProviderOperation.newDelete(Data.CONTENT_URI)
            .withSelection(selection, args.toTypedArray())
            .build()
        fun deleteValue(mimetype: String, column: String, value: String?) =
            value?.let { delete("$ofContact AND $column = ?", listOf(id, mimetype, it)) }
        return listOfNotNull(
            delete(ofContact, listOf(id, StructuredName.CONTENT_ITEM_TYPE)),
            deleteValue(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER, written.mobile),
            deleteValue(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER, written.landline),
            deleteValue(Email.CONTENT_ITEM_TYPE, Email.ADDRESS, written.email),
            deleteValue(Organization.CONTENT_ITEM_TYPE, Organization.COMPANY, written.company),
            delete(ofContact, listOf(id, SPEAKER_MIMETYPE)),
            delete(
                "$ofContact AND ${GroupMembership.GROUP_ROW_ID} = ?",
                listOf(id, GroupMembership.CONTENT_ITEM_TYPE, groupId.toString()),
            ),
        )
    }

    /** The rows of [contact]; without [rawContactId] they refer to the raw contact inserted first in the batch. */
    private fun appRows(contact: PhoneContact, groupId: Long, rawContactId: Long?): List<ContentProviderOperation> {
        fun row(mimetype: String, vararg values: Pair<String, Any?>): ContentProviderOperation {
            val builder = ContentProviderOperation.newInsert(Data.CONTENT_URI)
            if (rawContactId == null) {
                builder.withValueBackReference(Data.RAW_CONTACT_ID, 0)
            } else {
                builder.withValue(Data.RAW_CONTACT_ID, rawContactId)
            }
            builder.withValue(Data.MIMETYPE, mimetype)
            values.forEach { (key, value) -> builder.withValue(key, value) }
            return builder.build()
        }
        return listOfNotNull(
            row(
                StructuredName.CONTENT_ITEM_TYPE,
                StructuredName.GIVEN_NAME to contact.firstName,
                StructuredName.FAMILY_NAME to contact.lastName,
            ),
            contact.mobilePhone?.let {
                row(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER to it, Phone.TYPE to Phone.TYPE_MOBILE)
            },
            contact.landlinePhone?.let {
                row(Phone.CONTENT_ITEM_TYPE, Phone.NUMBER to it, Phone.TYPE to Phone.TYPE_HOME)
            },
            contact.email?.let { row(Email.CONTENT_ITEM_TYPE, Email.ADDRESS to it, Email.TYPE to Email.TYPE_OTHER) },
            contact.organization?.let { row(Organization.CONTENT_ITEM_TYPE, Organization.COMPANY to it) },
            row(
                SPEAKER_MIMETYPE,
                Data.DATA1 to contact.speakerId,
                Data.DATA2 to contact.mobilePhone,
                Data.DATA3 to contact.landlinePhone,
                Data.DATA4 to contact.email,
                Data.DATA5 to contact.organization,
            ),
            row(GroupMembership.CONTENT_ITEM_TYPE, GroupMembership.GROUP_ROW_ID to groupId),
        )
    }
}
