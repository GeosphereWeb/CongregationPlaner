package de.geosphere.congregationplaner.user.data

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Source
import de.geosphere.congregationplaner.auth.data.AndroidFirestoreProvider
import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.firestore.DemoModeGate
import de.geosphere.congregationplaner.firestore.awaitResult
import de.geosphere.congregationplaner.firestore.logFirestoreFailure
import de.geosphere.congregationplaner.firestore.observeDocuments
import de.geosphere.congregationplaner.firestore.runFirestoreCatching
import de.geosphere.congregationplaner.firestore.runFirestoreWrite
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
import de.geosphere.congregationplaner.user.domain.repository.AdminContactRepository
import de.geosphere.congregationplaner.user.domain.repository.UserRepository
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

actual fun createUserRepository(): UserRepository = FirestoreUserRepository(AndroidFirestoreProvider.firestore)
    .withAdminContacts(FirestoreAdminContactRepository(AndroidFirestoreProvider.firestore))

actual fun createAdminContactRepository(): AdminContactRepository =
    FirestoreAdminContactRepository(AndroidFirestoreProvider.firestore)

internal class FirestoreUserRepository(private val firestore: FirebaseFirestore) : UserRepository {
    override suspend fun getOrCreateUser(authUser: FirebaseUser, congregation: CongregationRef): Result<AppUser> =
        runFirestoreCatching("get or create user") {
            val document = firestore.collection(congregation.membersPath).document(authUser.uid)
            // Source.SERVER umgeht den Cache, damit Freigaben und Rollen sofort wirksam werden.
            val snapshot = document.get(Source.SERVER).awaitResult()
            if (snapshot.exists()) {
                toDomain(snapshot, congregation)
            } else {
                authUser.toNewAppUser(congregation).also { newUser ->
                    DemoModeGate.checkWritable()
                    document.set(newUser.toFirestoreFields()).awaitResult()
                }
            }
        }

    // Only states the server has confirmed: a pending own write (e.g. a new role) would start queries the server still
    // checks against the old roles and denies (CP-267). INCLUDE delivers the confirmation, which has no data change.
    override fun observeUser(congregation: CongregationRef, uid: String): Flow<AppUser?> = callbackFlow {
        val registration = firestore.collection(congregation.membersPath)
            .document(uid)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    logFirestoreFailure("observe user", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot?.metadata?.hasPendingWrites() == true) return@addSnapshotListener
                if (snapshot == null || !snapshot.exists()) {
                    trySend(null)
                    return@addSnapshotListener
                }
                runCatching { toDomain(snapshot, congregation) }
                    .onSuccess { trySend(it) }
                    .onFailure {
                        logFirestoreFailure("parse user snapshot", it)
                        close(it)
                    }
            }
        awaitClose { registration.remove() }
    }

    override suspend fun isGlobalAdmin(uid: String): Result<Boolean> = runFirestoreCatching("read admin flag") {
        firestore.collection(ADMINS_COLLECTION_PATH).document(uid).get(Source.SERVER).awaitResult().exists()
    }

    override fun observeGlobalAdminProfile(uid: String): Flow<MemberProfile> = callbackFlow {
        val registration = firestore.collection(ADMINS_COLLECTION_PATH)
            .document(uid)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    logFirestoreFailure("observe admin profile", error)
                    close(error)
                    return@addSnapshotListener
                }
                trySend(snapshot?.takeIf { it.exists() }?.toAdminProfile() ?: MemberProfile())
            }
        awaitClose { registration.remove() }
    }

    override suspend fun updateGlobalAdminProfile(uid: String, profile: MemberProfile): Result<Unit> =
        runFirestoreWrite("update admin profile") {
            firestore.collection(ADMINS_COLLECTION_PATH).document(uid).update(profile.toAdminFields()).awaitResult()
        }

    override fun observeMembers(congregation: CongregationRef): Flow<List<AppUser>> =
        observeDocuments(firestore.collection(congregation.membersPath), "member") { toDomain(it, congregation) }

    override fun observeServiceGroupMembers(congregation: CongregationRef, groupId: String): Flow<List<AppUser>> =
        observeDocuments(
            firestore.collection(congregation.membersPath).whereEqualTo(SERVICE_GROUP_ID_FIELD, groupId),
            "service group member",
        ) { toDomain(it, congregation) }

    override suspend fun createMemberWithoutAccount(
        congregation: CongregationRef,
        profile: MemberProfile,
    ): Result<AppUser> = runFirestoreWrite("create member without account") {
        // document() ohne Pfad vergibt eine zufällige ID, die nie mit einer Firebase-UID kollidiert.
        val document = firestore.collection(congregation.membersPath).document()
        profile.toNewMemberWithoutAccount(document.id, congregation).also { member ->
            document.set(member.toFirestoreFields()).awaitResult()
        }
    }

    override suspend fun updateMember(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        runFirestoreWrite("update member") {
            firestore.collection(congregation.membersPath)
                .document(member.uid)
                .update(member.toAccessFields())
                .awaitResult()
            member
        }

    override suspend fun updateMemberProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        runFirestoreWrite("update member profile") {
            firestore.collection(congregation.membersPath)
                .document(member.uid)
                .update(member.profile.toFirestoreFields())
                .awaitResult()
            member
        }

    override suspend fun updateOwnProfile(congregation: CongregationRef, member: AppUser): Result<AppUser> =
        runFirestoreWrite("update own profile") {
            firestore.collection(congregation.membersPath)
                .document(member.uid)
                .update(member.profile.toFirestoreFields().filterKeys { it in OWN_PROFILE_FIELDS })
                .awaitResult()
            member
        }

    override suspend fun removeMember(congregation: CongregationRef, uid: String): Result<Unit> =
        runFirestoreWrite("remove member") {
            firestore.collection(congregation.membersPath).document(uid).delete().awaitResult()
        }
}

private fun toDomain(document: DocumentSnapshot, congregation: CongregationRef): AppUser = AppUser(
    uid = document.id,
    email = document.getString("email"),
    displayName = document.getString("displayName"),
    approved = document.getBoolean("approved") ?: false,
    isDemo = document.getBoolean("demo") ?: false,
    roles = CongregationRole.fromValues(document.stringList("roles").orEmpty()),
    congregation = congregation,
    hasAccount = document.getBoolean("hasAccount") ?: true,
    profile = MemberProfile(
        lastName = document.getString("lastName").orEmpty(),
        firstName = document.getString("firstName").orEmpty(),
        gender = Gender.fromValue(document.getString("gender")),
        baptized = document.getBoolean("baptized") ?: false,
        appointment = Appointment.fromValue(document.getString("appointment")),
        mobilePhone = document.getString("mobilePhone").orEmpty(),
        landlinePhone = document.getString("landlinePhone").orEmpty(),
        isSpeaker = document.getBoolean("isSpeaker") ?: false,
        emails = document.stringList("emails").orEmpty().filterNotNull(),
        street = document.getString("street").orEmpty(),
        postalCode = document.getString("postalCode").orEmpty(),
        city = document.getString("city").orEmpty(),
        // Einträge der Liste, die keine Map sind, werden übersprungen; fehlende Felder sind leer.
        emergencyContacts = (document.get("emergencyContacts") as? List<*>).orEmpty()
            .mapNotNull { it as? Map<*, *> }
            .map { contact ->
                EmergencyContact(
                    name = contact["name"] as? String ?: "",
                    relation = contact["relation"] as? String ?: "",
                    phones = (contact["phones"] as? List<*>).orEmpty().filterIsInstance<String>(),
                    city = contact["city"] as? String ?: "",
                )
            },
        talkNumbers = (document.get("talkNumbers") as? List<*>).orEmpty().mapNotNull { (it as? Number)?.toInt() },
        familyHeadId = document.getString("familyHeadId"),
        relationToHead = FamilyRelation.fromValue(document.getString("relationToHead")),
        serviceGroupId = document.getString(SERVICE_GROUP_ID_FIELD),
        serviceGroupRole = ServiceGroupRole.fromValue(document.getString("serviceGroupRole")),
    ),
)

/** Die Felder, die ein Mitglied im eigenen Dokument ändern darf (`ownFields()` in den Rules). */
private val OWN_PROFILE_FIELDS = setOf(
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

/** Die Kontaktdaten im Admin-Dokument (`admins/{uid}`); die Rules erlauben genau diese fünf Felder. */
private fun MemberProfile.toAdminFields(): Map<String, Any> = mapOf(
    "lastName" to lastName,
    "firstName" to firstName,
    "mobilePhone" to mobilePhone,
    "landlinePhone" to landlinePhone,
    "emails" to emails,
)

private fun DocumentSnapshot.toAdminProfile(): MemberProfile = MemberProfile(
    lastName = getString("lastName").orEmpty(),
    firstName = getString("firstName").orEmpty(),
    mobilePhone = getString("mobilePhone").orEmpty(),
    landlinePhone = getString("landlinePhone").orEmpty(),
    emails = stringList("emails").orEmpty().filterNotNull(),
)

private fun DocumentSnapshot.stringList(field: String): List<String?>? = (get(field) as? List<*>)?.map { it as? String }

internal fun AppUser.toFirestoreFields(): Map<String, Any?> = mapOf(
    "email" to email,
    "displayName" to displayName,
    "hasAccount" to hasAccount,
) + toAccessFields() + profile.toFirestoreFields()

private fun AppUser.toAccessFields(): Map<String, Any> = mapOf(
    "approved" to approved,
    "roles" to roles.toStoredRoles(),
    "demo" to isDemo,
)

private fun MemberProfile.toFirestoreFields(): Map<String, Any?> = mapOf(
    "lastName" to lastName,
    "firstName" to firstName,
    "gender" to gender?.name,
    "baptized" to baptized,
    "appointment" to appointment.name,
    "mobilePhone" to mobilePhone,
    "landlinePhone" to landlinePhone,
    "isSpeaker" to isSpeaker,
    "talkNumbers" to talkNumbers,
    "familyHeadId" to familyHeadId,
    "relationToHead" to relationToHead?.name,
    SERVICE_GROUP_ID_FIELD to serviceGroupId,
    "serviceGroupRole" to serviceGroupRole?.name,
    "emails" to emails,
    "street" to street,
    "postalCode" to postalCode,
    "city" to city,
    // Eine leere Beziehung oder ein leerer Ort wird weggelassen; die Rules erlauben sie nur als optionales Feld.
    "emergencyContacts" to emergencyContacts.map { contact ->
        buildMap {
            put("name", contact.name)
            if (contact.relation.isNotEmpty()) put("relation", contact.relation)
            put("phones", contact.phones)
            if (contact.city.isNotEmpty()) put("city", contact.city)
        }
    },
)
