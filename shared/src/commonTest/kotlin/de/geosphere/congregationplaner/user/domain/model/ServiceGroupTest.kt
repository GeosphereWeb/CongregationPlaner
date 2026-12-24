package de.geosphere.congregationplaner.user.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ServiceGroupTest {
    private val north = ServiceGroup("g1", "Gruppe Nord")
    private val south = ServiceGroup("g2", "Gruppe Süd")

    private fun member(uid: String, groupId: String? = null, role: ServiceGroupRole? = null) =
        AppUser(uid = uid, profile = MemberProfile(serviceGroupId = groupId, serviceGroupRole = role))

    @Test
    fun `the overview lists leader and assistants first and keeps empty groups`() {
        val anna = member("anna", "g1")
        val ben = member("ben", "g1", ServiceGroupRole.ASSISTANT)
        val carl = member("carl", "g1")
        val dirk = member("dirk", "g1", ServiceGroupRole.LEADER)
        val emil = member("emil", "g1", ServiceGroupRole.ASSISTANT)
        val lea = member("lea")

        val overview = serviceGroupOverview(listOf(north, south), listOf(anna, ben, carl, dirk, emil, lea))

        assertEquals(
            listOf(
                ServiceGroupMembers(north, listOf(dirk, ben, emil, anna, carl)),
                ServiceGroupMembers(south, emptyList()),
            ),
            overview.groups,
        )
        assertEquals(listOf(lea), overview.unassigned)
    }

    @Test
    fun `members of an unknown group are unassigned`() {
        val anna = member("anna", "deleted")

        val overview = serviceGroupOverview(listOf(north), listOf(anna))

        assertEquals(ServiceGroupOverview(listOf(ServiceGroupMembers(north, emptyList())), listOf(anna)), overview)
    }

    @Test
    fun `unknown roles are ignored`() {
        assertEquals(ServiceGroupRole.LEADER, ServiceGroupRole.fromValue("LEADER"))
        assertNull(ServiceGroupRole.fromValue("CAPTAIN"))
        assertNull(ServiceGroupRole.fromValue(null))
    }
}
