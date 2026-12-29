package de.geosphere.congregationplaner.user.domain.usecase

import de.geosphere.congregationplaner.user.domain.model.Absence
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MemberProfileException
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.testing.FakeAbsenceRepository
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class MemberUseCasesTest {
    private val policy = UserPermissionPolicy()
    private val admin = AppUser(
        uid = "admin",
        approved = true,
        roles = setOf(CongregationRole.CONGREGATION_ADMIN),
        congregation = testCongregation,
    )

    @Test
    fun `members are sorted with pending users first and then by name`() = runBlocking {
        val repository = FakeUserRepository(
            members = listOf(
                AppUser(uid = "1", displayName = "Zoe", approved = true),
                AppUser(uid = "2", email = "neu@example.com"),
                AppUser(uid = "3", displayName = "anna", approved = true),
            ),
        )

        val members = ObserveMembersUseCase(repository)(testCongregation).first()

        assertEquals(listOf("2", "3", "1"), members.map { it.uid })
        assertEquals(testCongregation, repository.requestedCongregation)
    }

    @Test
    fun `members without account never count as pending and are sorted by last name`() = runBlocking {
        val repository = FakeUserRepository(
            members = listOf(
                AppUser(uid = "1", approved = true, profile = MemberProfile(lastName = "Zander", firstName = "Anna")),
                AppUser(uid = "2", hasAccount = false, profile = MemberProfile(lastName = "Berg", firstName = "Tim")),
                AppUser(uid = "3", approved = true, profile = MemberProfile(lastName = "Berg", firstName = "Lea")),
                AppUser(uid = "4", email = "neu@example.com"),
            ),
        )

        val members = ObserveMembersUseCase(repository)(testCongregation).first()

        assertEquals(listOf("4", "3", "2", "1"), members.map { it.uid })
    }

    @Test
    fun `approval needs an id an editable member and an account`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = SetMemberApprovalUseCase(repository, policy)

        assertIs<IllegalArgumentException>(useCase(admin, AppUser(uid = " "), true).exceptionOrNull())
        // The admin does not lock themselves out.
        assertIs<MemberProfileException.NotAllowed>(useCase(admin, admin, false).exceptionOrNull())
        assertIs<MemberProfileException.AccessWithoutAccount>(
            useCase(admin, AppUser(uid = "1", hasAccount = false), true).exceptionOrNull(),
        )
        assertTrue(repository.updatedMembers.isEmpty())

        val saved = useCase(admin, AppUser(uid = "1"), true).getOrThrow()
        assertTrue(saved.approved)
        assertEquals(listOf(saved), repository.updatedMembers)
    }

    @Test
    fun `roles are granted and removed while the needed admin role stays`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = SetMemberRoleUseCase(repository, policy)
        val otherAdmin = AppUser(uid = "2", approved = true, roles = setOf(CongregationRole.CONGREGATION_ADMIN))
        val members = listOf(admin, otherAdmin)
        val adminRole = CongregationRole.CONGREGATION_ADMIN

        val planner = useCase(admin, AppUser(uid = "1"), CongregationRole.TALK_PLANNER, true, members).getOrThrow()
        assertEquals(setOf(CongregationRole.TALK_PLANNER), planner.roles)
        assertEquals(emptySet(), useCase(admin, otherAdmin, adminRole, false, members).getOrThrow().roles)

        assertIs<MemberProfileException.NotAllowed>(useCase(admin, admin, adminRole, false, members).exceptionOrNull())
        assertIs<MemberProfileException.NotAllowed>(
            useCase(admin, otherAdmin, adminRole, false, listOf(otherAdmin)).exceptionOrNull(),
        )
        assertIs<MemberProfileException.AccessWithoutAccount>(
            useCase(admin, AppUser(uid = "3", hasAccount = false), adminRole, true, members).exceptionOrNull(),
        )
        assertEquals(2, repository.updatedMembers.size)
    }

    @Test
    fun `only an approved congregation admin changes members`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1")
        val notAllowed = listOf(
            admin.copy(roles = setOf(CongregationRole.TALK_PLANNER)),
            admin.copy(approved = false),
            admin.copy(congregation = null),
        )

        notAllowed.forEach { user ->
            listOf(
                SetMemberApprovalUseCase(repository, policy)(user, member, true).exceptionOrNull(),
                SetMemberRoleUseCase(repository, policy)(
                    user,
                    member,
                    CongregationRole.TALK_PLANNER,
                    true,
                    listOf(member),
                ).exceptionOrNull(),
                UpdateMemberProfileUseCase(repository, policy)(user, member).exceptionOrNull(),
                CreateMemberWithoutAccountUseCase(repository, policy)(user, named()).exceptionOrNull(),
                RemoveMemberUseCase(repository, FakeAbsenceRepository(), policy)(user, member).exceptionOrNull(),
            ).forEach { assertIs<MemberProfileException.NotAllowed>(it) }
        }
        assertTrue(repository.updatedMembers.isEmpty())
        assertTrue(repository.updatedProfiles.isEmpty())
        assertTrue(repository.createdMembers.isEmpty())
        assertTrue(repository.removedUids.isEmpty())
    }

    @Test
    fun `profile update trims input and saves only the profile`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(
            uid = "1",
            profile = MemberProfile(lastName = " Muster ", firstName = " Max ", mobilePhone = " 0170 123 "),
        )

        val saved = UpdateMemberProfileUseCase(repository, policy)(admin, member).getOrThrow()

        val expected = member.copy(
            profile = MemberProfile(lastName = "Muster", firstName = "Max", mobilePhone = "0170 123"),
        )
        assertEquals(expected, saved)
        assertEquals(listOf(expected), repository.updatedProfiles)
    }

    @Test
    fun `profile update rejects invalid profiles`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateMemberProfileUseCase(repository, policy)
        val member = AppUser(uid = "1")

        assertIs<IllegalArgumentException>(useCase(admin, AppUser(uid = "")).exceptionOrNull())
        suspend fun errorFor(profile: MemberProfile, hasAccount: Boolean = true) =
            useCase(admin, member.copy(hasAccount = hasAccount, profile = profile)).exceptionOrNull()

        assertIs<MemberProfileException.AppointmentNotAllowed>(
            errorFor(profile(Gender.FEMALE, baptized = true, elder = true)),
        )
        assertIs<MemberProfileException.AppointmentNotAllowed>(errorFor(profile(Gender.MALE, elder = true)))
        assertIs<MemberProfileException.SpeakerNotAllowed>(
            errorFor(MemberProfile(gender = Gender.FEMALE, isSpeaker = true)),
        )
        assertIs<MemberProfileException.SpeakerNotAllowed>(errorFor(MemberProfile(gender = null, isSpeaker = true)))
        // A brother without an appointment is no speaker.
        assertIs<MemberProfileException.SpeakerNotAllowed>(
            errorFor(profile(Gender.MALE, baptized = true).copy(isSpeaker = true)),
        )
        val brother = profile(Gender.MALE, baptized = true, elder = true).copy(isSpeaker = true)
        assertIs<MemberProfileException.InvalidTalks>(
            errorFor(brother.copy(isSpeaker = false, talkNumbers = listOf(1))),
        )
        assertIs<MemberProfileException.InvalidTalks>(errorFor(brother.copy(talkNumbers = listOf(0))))
        assertIs<MemberProfileException.InvalidTalks>(errorFor(brother.copy(talkNumbers = listOf(10_000))))
        assertIs<MemberProfileException.InvalidTalks>(errorFor(brother.copy(talkNumbers = (1..201).toList())))
        assertIs<MemberProfileException.InvalidPhone>(errorFor(MemberProfile(landlinePhone = "030-abc")))
        assertIs<MemberProfileException.NameTooLong>(errorFor(MemberProfile(lastName = "x".repeat(101))))
        // Members with account are recognisable by their login; without account the name is mandatory.
        assertIs<MemberProfileException.MissingName>(errorFor(MemberProfile(), hasAccount = false))
        assertTrue(repository.updatedProfiles.isEmpty())

        useCase(admin, member).getOrThrow()
        val elder = member.copy(profile = profile(Gender.MALE, baptized = true, elder = true))
        useCase(admin, elder).getOrThrow()
        val speaker = member.copy(profile = brother)
        useCase(admin, speaker).getOrThrow()
        val withTalks = speaker.copy(profile = speaker.profile.copy(talkNumbers = listOf(45, 12, 12)))
        useCase(admin, withTalks).getOrThrow()
        assertEquals(listOf(12, 45), repository.updatedProfiles.last().profile.talkNumbers)
        assertEquals(listOf(member, elder, speaker), repository.updatedProfiles.dropLast(1))
    }

    @Test
    fun `members without account need a name and are created through the repository`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = CreateMemberWithoutAccountUseCase(repository, policy)

        assertIs<MemberProfileException.MissingName>(
            useCase(admin, MemberProfile(lastName = "Muster", firstName = " ")).exceptionOrNull(),
        )
        assertTrue(repository.createdMembers.isEmpty())

        val created = useCase(
            admin,
            MemberProfile(lastName = " Muster", firstName = "Lena ", gender = Gender.FEMALE),
        ).getOrThrow()

        assertEquals(
            MemberProfile(lastName = "Muster", firstName = "Lena", gender = Gender.FEMALE),
            created.profile,
        )
        assertEquals(listOf(created), repository.createdMembers)
    }

    @Test
    fun `the family head must be another member without a head of his own`(): Unit = runBlocking {
        val head = AppUser(uid = "head", profile = MemberProfile(lastName = "Muster"))
        val spouse = AppUser(
            uid = "spouse",
            profile = MemberProfile(familyHeadId = "head", relationToHead = FamilyRelation.SPOUSE),
        )
        val other = AppUser(uid = "other")
        val repository = FakeUserRepository(members = listOf(head, spouse, other))
        val update = UpdateMemberProfileUseCase(repository, policy)
        val create = CreateMemberWithoutAccountUseCase(repository, policy)
        fun AppUser.inFamilyOf(headUid: String) =
            copy(profile = profile.copy(familyHeadId = headUid, relationToHead = FamilyRelation.CHILD))

        update(admin, other.inFamilyOf("head")).getOrThrow()
        update(admin, spouse).getOrThrow()
        assertIs<MemberProfileException.InvalidFamily>(update(admin, other.inFamilyOf("other")).exceptionOrNull())
        assertIs<MemberProfileException.InvalidFamily>(update(admin, other.inFamilyOf("spouse")).exceptionOrNull())
        assertIs<MemberProfileException.InvalidFamily>(update(admin, other.inFamilyOf("gone")).exceptionOrNull())
        // A head cannot join another family: no chains.
        assertIs<MemberProfileException.InvalidFamily>(update(admin, head.inFamilyOf("other")).exceptionOrNull())
        assertEquals(listOf("other", "spouse"), repository.updatedProfiles.map { it.uid })

        val child = MemberProfile(lastName = "Muster", firstName = "Tim", familyHeadId = "head")
        assertEquals(FamilyRelation.OTHER, create(admin, child.normalized()).getOrThrow().profile.relationToHead)
        assertIs<MemberProfileException.InvalidFamily>(
            create(admin, child.copy(familyHeadId = "spouse").normalized()).exceptionOrNull(),
        )
    }

    @Test
    fun `removing a family head dissolves the family or hands it to a new head`() = runBlocking {
        val head = AppUser(uid = "head")
        val spouse = AppUser(
            uid = "spouse",
            profile = MemberProfile(familyHeadId = "head", relationToHead = FamilyRelation.SPOUSE),
        )
        val repository = FakeUserRepository(members = listOf(head, spouse))
        val remove = RemoveMemberUseCase(repository, FakeAbsenceRepository(), policy)

        remove(admin, head).getOrThrow()
        assertEquals(MemberProfile(), repository.updatedProfiles.single().profile)
        assertEquals(listOf("head"), repository.removedUids)

        remove(admin, head, newFamilyHead = "account").getOrThrow()
        assertEquals(
            MemberProfile(familyHeadId = "account", relationToHead = FamilyRelation.SPOUSE),
            repository.updatedProfiles.last().profile,
        )
    }

    @Test
    fun `a failed family update keeps the head`() = runBlocking {
        val spouse = AppUser(uid = "spouse", profile = MemberProfile(familyHeadId = "head").normalized())
        val repository = FakeUserRepository(members = listOf(AppUser(uid = "head"), spouse))
        repository.updateProfileResult = Result.failure(IllegalStateException("offline"))

        assertTrue(
            RemoveMemberUseCase(repository, FakeAbsenceRepository(), policy)(admin, AppUser(uid = "head")).isFailure,
        )
        assertTrue(repository.removedUids.isEmpty())
    }

    @Test
    fun `removing a member deletes their absences`() = runBlocking {
        val repository = FakeUserRepository(members = listOf(AppUser(uid = "gone")))
        val own = Absence("a1", "gone", LocalDate(2027, 1, 3), LocalDate(2027, 1, 3))
        val other = own.copy(id = "a2", memberId = "stays")
        val absences = FakeAbsenceRepository(listOf(own, other))

        RemoveMemberUseCase(repository, absences, policy)(admin, AppUser(uid = "gone")).getOrThrow()

        assertEquals(listOf(other), absences.absences.value)
    }

    @Test
    fun `a failed removal keeps the absences`() = runBlocking {
        val repository = FakeUserRepository()
        repository.removeResult = Result.failure(IllegalStateException("offline"))
        val absence = Absence("a1", "1", LocalDate(2027, 1, 3), LocalDate(2027, 1, 3))
        val absences = FakeAbsenceRepository(listOf(absence))

        assertTrue(RemoveMemberUseCase(repository, absences, policy)(admin, AppUser(uid = "1")).isFailure)

        assertEquals(listOf(absence), absences.absences.value)
    }

    @Test
    fun `a removed member stays removed when the absences cannot be deleted`() = runBlocking {
        val repository = FakeUserRepository()
        val absences = FakeAbsenceRepository(
            listOf(Absence("a1", "1", LocalDate(2027, 1, 3), LocalDate(2027, 1, 3))),
        )
        absences.deleteResult = Result.failure(IllegalStateException("offline"))

        RemoveMemberUseCase(repository, absences, policy)(admin, AppUser(uid = "1")).getOrThrow()

        assertEquals(listOf("1"), repository.removedUids)
    }

    @Test
    fun `a cancelled removal is not reported as an error`(): Unit = runBlocking {
        val absences = FakeAbsenceRepository()
        absences.loadError = CancellationException()
        val remove = RemoveMemberUseCase(FakeUserRepository(), absences, policy)

        assertFailsWith<CancellationException> { remove(admin, AppUser(uid = "1")) }
    }

    @Test
    fun `remove rejects blank ids`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = RemoveMemberUseCase(repository, FakeAbsenceRepository(), policy)

        assertIs<IllegalArgumentException>(useCase(admin, AppUser(uid = "")).exceptionOrNull())
        useCase(admin, AppUser(uid = "1")).getOrThrow()
        assertEquals(listOf("1"), repository.removedUids)
    }

    @Test
    fun `a global admin without a member document saves the own profile in the admin document`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateOwnProfileUseCase(repository)
        // Even with a locally remembered congregation: nothing is ever saved in the member document.
        val globalAdmins = listOf(
            AppUser(uid = "1", approved = true, isGlobalAdmin = true, isMember = false),
            AppUser(
                uid = "1",
                approved = true,
                congregation = testCongregation,
                isGlobalAdmin = true,
                isMember = false,
            ),
        )

        globalAdmins.forEach { globalAdmin ->
            val saved = useCase(globalAdmin, named(mobilePhone = " 0170 123456 ")).getOrThrow()
            assertEquals("Muster", saved.profile.lastName)
            assertEquals("0170 123456", saved.profile.mobilePhone)
        }

        assertEquals(2, repository.updatedGlobalAdminProfiles.size)
        assertEquals("1", repository.updatedGlobalAdminProfiles.first().first)
        assertEquals("Muster", repository.updatedGlobalAdminProfiles.first().second.lastName)
        assertTrue(repository.updatedOwnProfiles.isEmpty())
    }

    @Test
    fun `a global admin profile needs both names and reports storage failures`(): Unit = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateOwnProfileUseCase(repository)
        val globalAdmin = AppUser(uid = "1", approved = true, isGlobalAdmin = true, isMember = false)

        assertIs<MemberProfileException.MissingName>(
            useCase(globalAdmin, MemberProfile(lastName = "Muster")).exceptionOrNull(),
        )
        assertTrue(repository.updatedGlobalAdminProfiles.isEmpty())

        repository.updateGlobalAdminProfileResult = Result.failure(IllegalStateException("denied"))
        assertIs<IllegalStateException>(useCase(globalAdmin, named()).exceptionOrNull())
    }

    @Test
    fun `a global admin who is a member saves in the member document`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation, isGlobalAdmin = true)

        UpdateOwnProfileUseCase(repository)(member, named()).getOrThrow()

        assertEquals(1, repository.updatedOwnProfiles.size)
        assertTrue(repository.updatedGlobalAdminProfiles.isEmpty())
    }

    @Test
    fun `own profile keeps up to three e-mails and drops empty ones`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateOwnProfileUseCase(repository)
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)

        val saved = useCase(member, named(emails = listOf(" max@beispiel.de ", "", "m.m@firma.org"))).getOrThrow()
        assertEquals(listOf("max@beispiel.de", "m.m@firma.org"), saved.profile.emails)

        assertIs<MemberProfileException.InvalidEmail>(
            useCase(member, named(emails = listOf("keine-adresse"))).exceptionOrNull(),
        )
        assertIs<MemberProfileException.TooManyEmails>(
            useCase(member, named(emails = listOf("a@b.de", "c@d.de", "e@f.de", "g@h.de"))).exceptionOrNull(),
        )
        assertEquals(1, repository.updatedOwnProfiles.size)
    }

    @Test
    fun `own profile keeps valid phones and rejects invalid ones`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateOwnProfileUseCase(repository)
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)

        val saved = useCase(member, named(mobilePhone = " 0170 123456 ", landlinePhone = "+49 (30) 1234-56"))
            .getOrThrow()
        assertEquals("0170 123456", saved.profile.mobilePhone)
        assertEquals("+49 (30) 1234-56", saved.profile.landlinePhone)

        assertIs<MemberProfileException.InvalidPhone>(
            useCase(member, named(mobilePhone = "0170-abc")).exceptionOrNull(),
        )
        assertEquals(1, repository.updatedOwnProfiles.size)
    }

    @Test
    fun `own name needs a congregation and both names within the limit`() = runBlocking {
        val repository = FakeUserRepository()
        val useCase = UpdateOwnProfileUseCase(repository)
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)

        assertIs<IllegalStateException>(useCase(member.copy(congregation = null), named()).exceptionOrNull())
        assertIs<MemberProfileException.MissingName>(useCase(member, named(lastName = " ")).exceptionOrNull())
        assertIs<MemberProfileException.MissingName>(useCase(member, named(firstName = "")).exceptionOrNull())
        val tooLong = "x".repeat(MemberProfile.MAX_NAME_LENGTH + 1)
        assertIs<MemberProfileException.NameTooLong>(useCase(member, named(lastName = tooLong)).exceptionOrNull())
        assertTrue(repository.updatedOwnProfiles.isEmpty())
    }

    @Test
    fun `own profile is trimmed and keeps the fields of the admin`() = runBlocking {
        val repository = FakeUserRepository()
        val profile = profile(Gender.MALE, baptized = true, elder = true).copy(mobilePhone = "0170", isSpeaker = true)
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation, profile = profile)
        // The form must not be able to change the fields of the admin.
        val form = profile.copy(lastName = " Muster ", firstName = " Max ", gender = Gender.FEMALE)

        val saved = UpdateOwnProfileUseCase(repository)(member, form.copy(isSpeaker = false)).getOrThrow()

        assertEquals(profile.copy(lastName = "Muster", firstName = "Max"), saved.profile)
        assertEquals(listOf(saved), repository.updatedOwnProfiles)
    }

    @Test
    fun `address and contacts are trimmed and empty contacts dropped`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)
        val form = named(
            street = " Hauptstr. 1 ",
            postalCode = " 10115",
            city = "Berlin ",
            emergencyContacts = listOf(
                EmergencyContact(" Anna Muster ", " Ehefrau ", listOf("01701234567", "", " 0201123456 ")),
                EmergencyContact(),
            ),
        )

        val saved = UpdateOwnProfileUseCase(repository)(member, form).getOrThrow().profile

        assertEquals("Hauptstr. 1, 10115, Berlin", listOf(saved.street, saved.postalCode, saved.city).joinToString())
        val contact = saved.emergencyContacts.single()
        assertEquals(
            EmergencyContact("Anna Muster", "Ehefrau", listOf("0170 1234567", "0201 123456"), "Essen"),
            contact,
        )
        assertEquals("Essen", contact.areaName)
    }

    @Test
    fun `normalized keeps a typed city and fills an empty one from the landline`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)
        val useCase = UpdateOwnProfileUseCase(repository)
        val landline = EmergencyContact("Anna", "", listOf("030 1234567"))
        suspend fun savedContact(contact: EmergencyContact) =
            useCase(member, named(emergencyContacts = listOf(contact))).getOrThrow().profile.emergencyContacts.single()

        assertEquals("Potsdam", savedContact(landline.copy(city = "  Potsdam ")).city)
        assertEquals(landline.areaName, savedContact(landline).city)
        assertEquals("Berlin", savedContact(landline).city)
        assertEquals("", savedContact(EmergencyContact("Anna", "", listOf("0170 1234567"))).city)
    }

    @Test
    fun `rejects an emergency contact city longer than 100`(): Unit = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)
        val contact = EmergencyContact("Anna", "", listOf("0170"), city = "x".repeat(101))

        val result = UpdateOwnProfileUseCase(repository)(member, named(emergencyContacts = listOf(contact)))

        assertIs<MemberProfileException.InvalidContact>(result.exceptionOrNull())
    }

    @Test
    fun `invalid incomplete or too many contacts and long addresses are rejected`(): Unit = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(uid = "1", approved = true, congregation = testCongregation)
        val useCase = UpdateOwnProfileUseCase(repository)
        val contact = EmergencyContact("Anna", "", listOf("0170"))
        suspend fun errorFor(form: MemberProfile) = useCase(member, form).exceptionOrNull()

        assertIs<MemberProfileException.IncompleteContact>(
            errorFor(named(emergencyContacts = listOf(EmergencyContact("Anna")))),
        )
        assertIs<MemberProfileException.InvalidContact>(
            errorFor(named(emergencyContacts = listOf(contact.copy(phones = listOf("abc"))))),
        )
        assertIs<MemberProfileException.TooManyPhones>(
            errorFor(
                named(emergencyContacts = listOf(contact.copy(phones = listOf("0170", "030 1", "0201 2", "089 3")))),
            ),
        )
        assertIs<MemberProfileException.TooManyContacts>(errorFor(named(emergencyContacts = List(6) { contact })))
        assertIs<MemberProfileException.AddressTooLong>(errorFor(named(postalCode = "12345678901")))
        assertTrue(repository.updatedOwnProfiles.isEmpty())

        useCase(member, named(emergencyContacts = List(MemberProfile.MAX_EMERGENCY_CONTACTS) { contact })).getOrThrow()
    }

    @Test
    fun `the admin saves address and contacts of a member`() = runBlocking {
        val repository = FakeUserRepository()
        val member = AppUser(
            uid = "1",
            profile = MemberProfile(
                city = " Berlin ",
                emergencyContacts = listOf(EmergencyContact("Anna", "", listOf("0170"))),
            ),
        )

        val saved = UpdateMemberProfileUseCase(repository, policy)(admin, member).getOrThrow()

        assertEquals("Berlin", saved.profile.city)
        assertEquals(listOf(saved), repository.updatedProfiles)
    }

    private fun named(
        lastName: String = "Muster",
        firstName: String = "Max",
        mobilePhone: String = "",
        landlinePhone: String = "",
        emails: List<String> = emptyList(),
        street: String = "",
        postalCode: String = "",
        city: String = "",
        emergencyContacts: List<EmergencyContact> = emptyList(),
    ) = MemberProfile(
        lastName = lastName,
        firstName = firstName,
        mobilePhone = mobilePhone,
        landlinePhone = landlinePhone,
        emails = emails,
        street = street,
        postalCode = postalCode,
        city = city,
        emergencyContacts = emergencyContacts,
    )
    private fun profile(gender: Gender, baptized: Boolean = false, elder: Boolean = false) = MemberProfile(
        gender = gender,
        baptized = baptized,
        appointment = if (elder) Appointment.ELDER else Appointment.NONE,
    )
}
