package de.geosphere.congregationplaner.user.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class FamilyOverviewTest {
    private fun member(
        uid: String,
        firstName: String,
        lastName: String = "Muster",
        head: String? = null,
        relation: FamilyRelation? = null,
    ) = AppUser(
        uid = uid,
        profile = MemberProfile(
            lastName = lastName,
            firstName = firstName,
            familyHeadId = head,
            relationToHead = relation,
        ),
    )

    private val max = member("max", "Max")
    private val anna = member("anna", "Anna", head = "max", relation = FamilyRelation.SPOUSE)
    private val tim = member("tim", "Tim", head = "max", relation = FamilyRelation.CHILD)
    private val ben = member("ben", "Ben", head = "max", relation = FamilyRelation.CHILD)
    private val oma = member("oma", "Adele", head = "max", relation = FamilyRelation.OTHER)
    private val lea = member("lea", "Lea")

    @Test
    fun `families list the head and then spouse children and others`() {
        val overview = familyOverview(listOf(tim, ben, oma, max, anna, lea))

        assertEquals(listOf(Family(max, listOf(anna, ben, tim, oma))), overview.families)
        assertEquals(listOf(lea), overview.singles)
        assertEquals("Familie Muster", overview.families.single().title)
    }

    @Test
    fun `a member whose head is gone is listed without family`() {
        assertEquals(FamilyOverview(emptyList(), listOf(anna)), familyOverview(listOf(anna)))
    }

    @Test
    fun `chained heads still list every member exactly once`() {
        val members = listOf(member("a", "A", head = "b"), member("b", "B", head = "c"), member("c", "C"))

        val overview = familyOverview(members)

        val listed = overview.families.flatMap { listOf(it.head) + it.relatives } + overview.singles
        assertEquals(listOf("a", "b", "c"), listed.map { it.uid }.sorted())
    }

    @Test
    fun `a head without last name gives the family their label`() {
        assertEquals("Familie Max", Family(member("max", "Max", lastName = ""), emptyList()).title)
    }

    @Test
    fun `families are sorted by the name of the head and singles keep their order`() {
        val zoe = member("zoe", "Zoe", lastName = "Alt")
        val paul = member("paul", "Paul", head = "zoe", relation = FamilyRelation.SPOUSE)
        val kai = member("kai", "Kai")

        val overview = familyOverview(listOf(lea, max, kai, paul, zoe, anna))

        assertEquals(listOf("zoe", "max"), overview.families.map { it.head.uid })
        assertEquals(listOf(lea, kai), overview.singles)
    }
}
