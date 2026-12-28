package de.geosphere.congregationplaner.user.presentation.servicegroup

import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.duty_assistant
import congregationplaner.shared.generated.resources.member_address
import congregationplaner.shared.generated.resources.member_contact_person
import congregationplaner.shared.generated.resources.member_email
import congregationplaner.shared.generated.resources.member_emergency
import congregationplaner.shared.generated.resources.member_landline
import congregationplaner.shared.generated.resources.member_mobile
import congregationplaner.shared.generated.resources.member_no_contact
import congregationplaner.shared.generated.resources.relation_spouse
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.presentation.text.rawText
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroup
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import de.geosphere.congregationplaner.user.domain.permission.UserPermissionPolicy
import de.geosphere.congregationplaner.user.domain.repository.ServiceGroupRepository
import de.geosphere.congregationplaner.user.domain.usecase.ObserveOwnServiceGroupUseCase
import de.geosphere.congregationplaner.user.testing.FakeServiceGroupRepository
import de.geosphere.congregationplaner.user.testing.FakeUserRepository
import de.geosphere.congregationplaner.user.testing.testCongregation
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OwnServiceGroupViewModelTest {
    private val helper = AppUser(
        uid = "helper",
        approved = true,
        congregation = testCongregation,
        profile = MemberProfile(
            lastName = "Muster",
            firstName = "Max",
            serviceGroupId = "g1",
            serviceGroupRole = ServiceGroupRole.ASSISTANT,
        ),
    )
    private val wife = AppUser(
        uid = "wife",
        profile = MemberProfile(
            lastName = "Muster",
            firstName = "Anna",
            familyHeadId = "helper",
            relationToHead = FamilyRelation.SPOUSE,
            serviceGroupId = "g1",
        ),
    )

    // Her head belongs to another group and is not visible here.
    private val single = AppUser(
        uid = "single",
        profile = MemberProfile(
            lastName = "Alt",
            familyHeadId = "elsewhere",
            relationToHead = FamilyRelation.CHILD,
            serviceGroupId = "g1",
        ),
    )
    private val other = AppUser(uid = "other", profile = MemberProfile(lastName = "Berg", serviceGroupId = "g2"))

    private val users = FakeUserRepository(members = listOf(helper, wife, single, other))
    private val groups =
        FakeServiceGroupRepository(listOf(ServiceGroup("g1", "Gruppe Nord"), ServiceGroup("g2", "Gruppe Süd")))
    private lateinit var viewModel: OwnServiceGroupViewModel
    private val state get() = viewModel.uiState.value

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        val policy = UserPermissionPolicy()
        viewModel = OwnServiceGroupViewModel(ObserveOwnServiceGroupUseCase(users, groups, policy), policy)
    }

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `the group is arranged by families`() {
        viewModel.onCurrentUserChanged(helper)

        assertEquals("Gruppe Nord", state.name)
        assertEquals(listOf(wife), state.members.families.single().relatives)
        assertEquals(listOf(single), state.members.singles)
        assertTrue(state.canView)
        assertFalse(state.isLoading)
    }

    @Test
    fun `withdrawing the role clears the members at once`() {
        viewModel.onCurrentUserChanged(helper)

        viewModel.onCurrentUserChanged(helper.copy(profile = helper.profile.copy(serviceGroupRole = null)))

        assertFalse(state.canView)
        assertNull(state.name)
        assertTrue(state.members.families.isEmpty() && state.members.singles.isEmpty())
    }

    @Test
    fun `another group is loaded after a change`() {
        viewModel.onCurrentUserChanged(helper)

        viewModel.onCurrentUserChanged(helper.copy(profile = helper.profile.copy(serviceGroupId = "g2")))

        assertEquals("Gruppe Süd", state.name)
        assertEquals(listOf(other), state.members.singles)
    }

    @Test
    fun `other changes of the user keep the loaded group`() {
        viewModel.onCurrentUserChanged(helper)
        groups.observeError = IllegalStateException("must not be read again")

        viewModel.onCurrentUserChanged(helper.copy(displayName = "Max"))

        assertEquals("Gruppe Nord", state.name)
        assertNull(state.errorMessage)
    }

    @Test
    fun `a failure while loading is reported and can be dismissed`() {
        groups.observeError = IllegalStateException("offline")

        viewModel.onCurrentUserChanged(helper)

        assertEquals(rawText("offline"), state.errorMessage)
        assertFalse(state.isLoading)
        viewModel.dismissError()
        assertNull(state.errorMessage)
    }

    @Test
    fun `losing the access clears the members and the next change of the user loads again`() {
        val denied = CompletableDeferred<Unit>()
        val failing = object : ServiceGroupRepository by groups {
            override fun observeServiceGroup(congregation: CongregationRef, id: String): Flow<ServiceGroup?> = flow {
                emit(ServiceGroup(id, "Gruppe Nord"))
                if (!denied.isCompleted) {
                    denied.await()
                    error("PERMISSION_DENIED")
                }
            }
        }
        val policy = UserPermissionPolicy()
        viewModel = OwnServiceGroupViewModel(ObserveOwnServiceGroupUseCase(users, failing, policy), policy)
        viewModel.onCurrentUserChanged(helper)
        assertEquals("Gruppe Nord", state.name)

        denied.complete(Unit)

        assertEquals(rawText("PERMISSION_DENIED"), state.errorMessage)
        assertNull(state.name)
        assertTrue(state.members.families.isEmpty() && state.members.singles.isEmpty())

        viewModel.onCurrentUserChanged(helper.copy(displayName = "Max"))
        assertEquals("Gruppe Nord", state.name)
        assertNull(state.errorMessage)
    }

    @Test
    fun `the details list only what is recorded`() {
        val member = AppUser(
            uid = "1",
            email = "max@example.com",
            profile = MemberProfile(
                mobilePhone = "0170 1",
                landlinePhone = "030 2",
                emails = listOf("max@work.example", "max@example.com"),
                street = "Weg 1",
                postalCode = "10115",
                city = "Berlin",
                emergencyContacts = listOf(
                    EmergencyContact("Lea", "Tochter", listOf("0171 3", "040 4"), "Hamburg"),
                    EmergencyContact("Tom", phones = listOf("0172 5")),
                ),
            ),
        )

        assertEquals(
            listOf(
                UiText(Res.string.member_mobile, listOf("0170 1")),
                UiText(Res.string.member_landline, listOf("030 2")),
                UiText(Res.string.member_email, listOf("max@example.com")),
                UiText(Res.string.member_email, listOf("max@work.example")),
                UiText(Res.string.member_address, listOf("Weg 1, 10115 Berlin")),
                UiText(Res.string.member_emergency, listOf("Lea (Tochter, Hamburg): 0171 3, 040 4")),
                UiText(Res.string.member_emergency, listOf("Tom: 0172 5")),
            ),
            memberDetails(member),
        )
        assertEquals(
            listOf(UiText(Res.string.member_address, listOf("Berlin"))),
            memberDetails(AppUser(profile = MemberProfile(city = "Berlin"))),
        )
        assertEquals(listOf(UiText(Res.string.member_no_contact)), memberDetails(AppUser(uid = "2")))
    }

    @Test
    fun `the contact uses the login address before the others`() {
        val profile = MemberProfile(mobilePhone = "0170 1", landlinePhone = "030 2", emails = listOf("b@example.com"))

        assertEquals("a@example.com", memberContact(AppUser(email = "a@example.com", profile = profile)).email)
        assertEquals("b@example.com", memberContact(AppUser(profile = profile)).email)
        assertEquals("0170 1", memberContact(AppUser(profile = profile)).mobilePhone)
        assertEquals("030 2", memberContact(AppUser(profile = profile)).landlinePhone)
        assertEquals("", memberContact(AppUser(uid = "1")).email)
    }

    @Test
    fun `the row names family role and task`() {
        assertEquals(
            listOf(UiText(Res.string.member_contact_person), UiText(Res.string.duty_assistant)),
            memberPlace(helper, isHead = true),
        )
        assertEquals(listOf(UiText(Res.string.relation_spouse)), memberPlace(wife, isHead = false))
        assertTrue(memberPlace(other, isHead = false).isEmpty())
        // The relation to a head of another group says nothing here.
        assertTrue(memberPlace(single, isHead = null).isEmpty())
    }
}
