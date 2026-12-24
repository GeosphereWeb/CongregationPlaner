package de.geosphere.congregationplaner.user.data

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import de.geosphere.congregationplaner.auth.data.FirebaseAuthManager
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.firestore.DesktopLiveSource
import de.geosphere.congregationplaner.firestore.FirestoreRestClient
import de.geosphere.congregationplaner.firestore.FirestoreRestDocument
import de.geosphere.congregationplaner.firestore.booleanField
import de.geosphere.congregationplaner.firestore.encode
import de.geosphere.congregationplaner.firestore.firestoreBoolean
import de.geosphere.congregationplaner.firestore.firestoreFields
import de.geosphere.congregationplaner.firestore.firestoreIntegerArray
import de.geosphere.congregationplaner.firestore.firestoreNullableString
import de.geosphere.congregationplaner.firestore.firestoreString
import de.geosphere.congregationplaner.firestore.firestoreStringArray
import de.geosphere.congregationplaner.firestore.intArrayField
import de.geosphere.congregationplaner.firestore.observe
import de.geosphere.congregationplaner.firestore.observeDocument
import de.geosphere.congregationplaner.firestore.optionalBooleanField
import de.geosphere.congregationplaner.firestore.optionalStringField
import de.geosphere.congregationplaner.firestore.parseDocument
import de.geosphere.congregationplaner.firestore.parseDocuments
import de.geosphere.congregationplaner.firestore.runCatchingIo
import de.geosphere.congregationplaner.firestore.stringArrayField
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.user.data.mappers.toStoredRoles
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import kotlinx.coroutines.flow.Flow
import java.net.http.HttpClient

internal class FirestoreRestUserRepository(
    httpClient: HttpClient = FirestoreRestClient.defaultHttpClient(),
    idTokenProvider: () -> String? = FirebaseAuthManager::currentUserIdToken,
    private val live: DesktopLiveSource? = null,
) : UserRepository {
    private val client = FirestoreRestClient(httpClient, idTokenProvider, "Sign in before accessing user data.")

    override suspend fun getOrCreateUser(authUser: FirebaseUser, congregation: CongregationRef): Result<AppUser> =
        runCatchingIo {
            fetchUser(congregation, authUser.uid) ?: createUser(congregation, authUser.toNewAppUser(congregation))
        }

    override fun observeUser(congregation: CongregationRef, uid: String): Flow<AppUser?> =
        live.observeDocument(client, congregation.membersPath, uid) { document -> document?.toUser(congregation) }

    override suspend fun isGlobalAdmin(uid: String): Result<Boolean> = runCatchingIo {
        client.requestOrNull("GET", client.documentUrl(ADMINS_COLLECTION_PATH, uid)) != null
    }

    override fun observeGlobalAdminProfile(uid: String): Flow<MemberProfile> =
        live.observeDocument(client, ADMINS_COLLECTION_PATH, uid) { document ->
            document?.fields?.toAdminProfile() ?: MemberProfile()
        }

    override suspend fun updateGlobalAdminProfile(uid: String, profile: MemberProfile): Result<Unit> = runCatchingIo {
        // currentDocument.exists: das Admin-Dokument legt nur die Konsole an, ein PATCH darf es nicht neu erzeugen.
        client.request(
            method = "PATCH",
            url = "${client.documentUrl(ADMINS_COLLECTION_PATH, uid)}?${client.updateMask(ADMIN_FIELD_NAMES)}" +
                "&currentDocument.exists=true",
            body = firestoreFields(profile.adminFields()),
        )
    }

    override fun observeMembers(congregation: CongregationRef): Flow<List<AppUser>> = live.observe(
        "members:$congregation",
        { collection(congregation.membersPath) },
        {
            parseDocuments(client.request("GET", "${client.collectionUrl(congregation.membersPath)}?pageSize=1000"))
        },
    ) { documents -> documents.map { it.toUser(congregation) } }

    override fun observeServiceGroupMembers(congregation: CongregationRef, groupId: String): Flow<List<AppUser>> =
        live.observe(
            "members:$congregation:$groupId",
            { equalTo(congregation.membersPath, SERVICE_GROUP_ID_FIELD, groupId) },
            {
                val url = "${client.collectionUrl(congregation.documentPath)}:runQuery"
                // Each result row holds a document, except the row that only reports the read time.
                JsonParser.parseString(client.request("POST", url, serviceGroupQuery(groupId)))
                    .asJsonArray
                    .mapNotNull { row -> row.asJsonObject.getAsJsonObject("document") }
                    .map { parseDocument(it) }
            },
        ) { documents -> documents.map { it.toUser(congregation) } }

    override suspend fun createMemberWithoutAccount(
        congregation: CongregationRef,
        profile: MemberProfile,
    ): Result<AppUser> = runCatchingIo {
        // Ohne documentId vergibt Firestore eine zufällige ID, die nie mit einer Firebase-UID kollidiert.
        val fields = profile.toNewMemberWithoutAccount(uid = "", congregation).allFields()
        parseDocument(client.request("POST", client.collectionUrl(congregation.membersPath), firestoreFields(fields)))
            .toUser(congregation)
    }

    override suspend fun updateMember(congregation: CongregationRef, member: AppUser): Result<AppUser> = runCatchingIo {
        // currentDocument.exists verhindert, dass ein PATCH auf ein entferntes Mitglied es neu anlegt.
        client.request(
            method = "PATCH",
            url = "${documentUrl(congregation, member.uid)}?${client.updateMask(ACCESS_FIELD_NAMES)}" +
                "&currentDocument.exists=true",
            body = firestoreFields(member.accessFields()),
        )
        member
    }

    override suspend fun updateMemberProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        runCatchingIo {
            client.request(
                method = "PATCH",
                url = "${documentUrl(congregation, member.uid)}?${client.updateMask(PROFILE_FIELD_NAMES)}" +
                    "&currentDocument.exists=true",
                body = firestoreFields(member.profile.fields()),
            )
            member
        }

    override suspend fun updateOwnProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        runCatchingIo {
            client.request(
                method = "PATCH",
                url = "${documentUrl(congregation, member.uid)}?${client.updateMask(OWN_PROFILE_FIELD_NAMES)}" +
                    "&currentDocument.exists=true",
                body = firestoreFields(
                    JsonObject().apply {
                        member.profile.fields().entrySet()
                            .filter { (name, _) -> name in OWN_PROFILE_FIELD_NAMES }
                            .forEach { (name, value) -> add(name, value) }
                    },
                ),
            )
            member
        }

    override suspend fun removeMember(congregation: CongregationRef, uid: String): Result<Unit> = runCatchingIo {
        client.request("DELETE", documentUrl(congregation, uid))
    }

    private fun fetchUser(congregation: CongregationRef, uid: String): AppUser? =
        client.requestOrNull("GET", documentUrl(congregation, uid))?.let { parseDocument(it).toUser(congregation) }

    private fun createUser(congregation: CongregationRef, user: AppUser): AppUser {
        val url = "${client.collectionUrl(congregation.membersPath)}?documentId=${encode(user.uid)}"
        return parseDocument(client.request("POST", url, firestoreFields(user.allFields()))).toUser(congregation)
    }

    private fun documentUrl(congregation: CongregationRef, uid: String): String =
        client.documentUrl(congregation.membersPath, uid)

    private fun FirestoreRestDocument.toUser(congregation: CongregationRef): AppUser = AppUser(
        uid = id,
        email = fields.optionalStringField("email"),
        displayName = fields.optionalStringField("displayName"),
        approved = fields.booleanField("approved"),
        isDemo = fields.optionalBooleanField("demo") ?: false,
        roles = CongregationRole.fromValues(fields.stringArrayField("roles")),
        congregation = congregation,
        hasAccount = fields.optionalBooleanField("hasAccount") ?: true,
        profile = MemberProfile(
            lastName = fields.optionalStringField("lastName").orEmpty(),
            firstName = fields.optionalStringField("firstName").orEmpty(),
            gender = Gender.fromValue(fields.optionalStringField("gender")),
            baptized = fields.booleanField("baptized"),
            appointment = Appointment.fromValue(fields.optionalStringField("appointment")),
            mobilePhone = fields.optionalStringField("mobilePhone").orEmpty(),
            landlinePhone = fields.optionalStringField("landlinePhone").orEmpty(),
            isSpeaker = fields.booleanField("isSpeaker"),
            emails = fields.stringArrayField("emails").filterNotNull(),
            street = fields.optionalStringField("street").orEmpty(),
            postalCode = fields.optionalStringField("postalCode").orEmpty(),
            city = fields.optionalStringField("city").orEmpty(),
            emergencyContacts = fields.emergencyContacts(),
            talkNumbers = fields.intArrayField("talkNumbers"),
            familyHeadId = fields.optionalStringField("familyHeadId"),
            relationToHead = FamilyRelation.fromValue(fields.optionalStringField("relationToHead")),
            serviceGroupId = fields.optionalStringField(SERVICE_GROUP_ID_FIELD),
            serviceGroupRole = ServiceGroupRole.fromValue(fields.optionalStringField("serviceGroupRole")),
        ),
    )

    // Einträge der Liste, die keine Map sind, werden übersprungen; fehlende Felder sind leer.
    private fun JsonObject.emergencyContacts(): List<EmergencyContact> =
        get("emergencyContacts")?.takeIf { it.isJsonObject }?.asJsonObject
            ?.getAsJsonObject("arrayValue")
            ?.getAsJsonArray("values")
            ?.mapNotNull { value ->
                value.asJsonObject.getAsJsonObject("mapValue")?.getAsJsonObject("fields")?.let { contact ->
                    EmergencyContact(
                        name = contact.optionalStringField("name").orEmpty(),
                        relation = contact.optionalStringField("relation").orEmpty(),
                        phones = contact.stringArrayField("phones").filterNotNull(),
                        city = contact.optionalStringField("city").orEmpty(),
                    )
                }
            }
            .orEmpty()

    private companion object {
        val ACCESS_FIELD_NAMES = listOf("approved", "roles", "demo")

        /** Die Kontaktdaten im Admin-Dokument; die Rules erlauben genau diese fünf Felder. */
        val ADMIN_FIELD_NAMES = listOf("lastName", "firstName", "mobilePhone", "landlinePhone", "emails")

        /** Die Felder, die ein Mitglied im eigenen Dokument ändern darf (`ownFields()` in den Rules). */
        val OWN_PROFILE_FIELD_NAMES = listOf(
            "lastName",
            "firstName",
            "mobilePhone",
            "landlinePhone",
            "emails",
            "street",
            "postalCode",
            "city",
            "emergencyContacts",
        )
        val PROFILE_FIELD_NAMES =
            OWN_PROFILE_FIELD_NAMES + listOf(
                "gender",
                "baptized",
                "appointment",
                "isSpeaker",
                "talkNumbers",
                "familyHeadId",
                "relationToHead",
                SERVICE_GROUP_ID_FIELD,
                "serviceGroupRole",
            )
    }
}

/** Structured query: the members whose service group is [groupId]; the rules demand exactly this filter. */
private fun serviceGroupQuery(groupId: String): String {
    val filter = JsonObject().apply {
        add("field", JsonObject().apply { addProperty("fieldPath", SERVICE_GROUP_ID_FIELD) })
        addProperty("op", "EQUAL")
        add("value", firestoreString(groupId))
    }
    val query = JsonObject().apply {
        val members = JsonObject().apply { addProperty("collectionId", CongregationRef.MEMBERS_SUBCOLLECTION) }
        add("from", JsonArray().apply { add(members) })
        add("where", JsonObject().apply { add("fieldFilter", filter) })
    }
    return JsonObject().apply { add("structuredQuery", query) }.toString()
}

private fun MemberProfile.adminFields(): JsonObject = JsonObject().apply {
    add("lastName", firestoreString(lastName))
    add("firstName", firestoreString(firstName))
    add("mobilePhone", firestoreString(mobilePhone))
    add("landlinePhone", firestoreString(landlinePhone))
    add("emails", firestoreStringArray(emails))
}

private fun JsonObject.toAdminProfile(): MemberProfile = MemberProfile(
    lastName = optionalStringField("lastName").orEmpty(),
    firstName = optionalStringField("firstName").orEmpty(),
    mobilePhone = optionalStringField("mobilePhone").orEmpty(),
    landlinePhone = optionalStringField("landlinePhone").orEmpty(),
    emails = stringArrayField("emails").filterNotNull(),
)

internal fun AppUser.allFields(): JsonObject = accessFields().apply {
    add("email", firestoreNullableString(email))
    add("displayName", firestoreNullableString(displayName))
    add("hasAccount", firestoreBoolean(hasAccount))
    profile.fields().entrySet().forEach { (name, value) -> add(name, value) }
}

internal fun AppUser.accessFields(): JsonObject = JsonObject().apply {
    add("approved", firestoreBoolean(approved))
    add("roles", firestoreStringArray(roles.toStoredRoles()))
    add("demo", firestoreBoolean(isDemo))
}

private fun MemberProfile.fields(): JsonObject = JsonObject().apply {
    add("lastName", firestoreString(lastName))
    add("firstName", firestoreString(firstName))
    add("gender", firestoreNullableString(gender?.name))
    add("baptized", firestoreBoolean(baptized))
    add("appointment", firestoreString(appointment.name))
    add("mobilePhone", firestoreString(mobilePhone))
    add("landlinePhone", firestoreString(landlinePhone))
    add("isSpeaker", firestoreBoolean(isSpeaker))
    add("talkNumbers", firestoreIntegerArray(talkNumbers))
    add("familyHeadId", firestoreNullableString(familyHeadId))
    add("relationToHead", firestoreNullableString(relationToHead?.name))
    add(SERVICE_GROUP_ID_FIELD, firestoreNullableString(serviceGroupId))
    add("serviceGroupRole", firestoreNullableString(serviceGroupRole?.name))
    add("emails", firestoreStringArray(emails))
    add("street", firestoreString(street))
    add("postalCode", firestoreString(postalCode))
    add("city", firestoreString(city))
    // Eine leere Beziehung oder ein leerer Ort wird weggelassen; die Rules erlauben sie nur als optionales Feld.
    val contacts = JsonArray().apply {
        emergencyContacts.forEach { contact ->
            val fields = JsonObject().apply {
                add("name", firestoreString(contact.name))
                if (contact.relation.isNotEmpty()) add("relation", firestoreString(contact.relation))
                add("phones", firestoreStringArray(contact.phones))
                if (contact.city.isNotEmpty()) add("city", firestoreString(contact.city))
            }
            add(JsonObject().apply { add("mapValue", JsonObject().apply { add("fields", fields) }) })
        }
    }
    add(
        "emergencyContacts",
        JsonObject().apply {
            add("arrayValue", JsonObject().apply { add("values", contacts) })
        },
    )
}
