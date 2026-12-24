package de.geosphere.congregationplaner.user.data

import de.geosphere.congregationplaner.auth.domain.repository.FirebaseUser
import de.geosphere.congregationplaner.firestore.DemoModeException
import de.geosphere.congregationplaner.firestore.DemoModeGate
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.FakeResponse
import de.geosphere.congregationplaner.testing.FakeFirestoreRestServer.RecordedRequest
import de.geosphere.congregationplaner.testing.withFirestoreRestConfig
import de.geosphere.congregationplaner.user.domain.model.AppUser
import de.geosphere.congregationplaner.user.domain.model.Appointment
import de.geosphere.congregationplaner.user.domain.model.CongregationRole
import de.geosphere.congregationplaner.user.domain.model.EmergencyContact
import de.geosphere.congregationplaner.user.domain.model.FamilyRelation
import de.geosphere.congregationplaner.user.domain.model.Gender
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.ServiceGroupRole
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.io.IOException
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FirestoreRestUserRepositoryTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val membersPath = "${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.membersPath}"

    /** The fields a member changes in the own document, in the order of the update mask. */
    private val ownFields = listOf(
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

    private val authUser = object : FirebaseUser {
        override val uid: String = "uid-1"
        override val email: String? = "user@example.com"
        override val displayName: String? = null
        override val idToken: String? = "token-123"
    }

    @Test
    fun `getOrCreateUser returns existing member document`() = runWithServer({
        FakeResponse(200, memberDocument(approved = true, roles = listOf("CONGREGATION_ADMIN")))
    }) { server, repository ->
        val user = repository.getOrCreateUser(authUser, congregation).getOrThrow()

        assertEquals(
            AppUser(
                uid = "uid-1",
                email = "user@example.com",
                displayName = "User",
                approved = true,
                roles = setOf(CongregationRole.CONGREGATION_ADMIN),
                congregation = congregation,
            ),
            user,
        )
        val request = server.requests.single()
        assertEquals("GET", request.method)
        assertEquals("$membersPath/uid-1", request.path)
        assertEquals("Bearer token-123", request.authorization)
    }

    @Test
    fun `in demo mode writes fail before any request while reads still go out`() = runWithServer({
        FakeResponse(200, memberDocument(approved = true, roles = emptyList()))
    }) { server, repository ->
        DemoModeGate.set(true)
        try {
            val member = AppUser(uid = "uid-1", approved = true, congregation = congregation)

            assertIs<DemoModeException>(repository.updateMember(congregation, member).exceptionOrNull())
            assertTrue(server.requests.isEmpty())
            assertTrue(repository.getOrCreateUser(authUser, congregation).isSuccess)
            assertEquals(listOf("GET"), server.requests.map { it.method })
        } finally {
            DemoModeGate.set(false)
        }
    }

    @Test
    fun `reads the demo flag of a member`() = runWithServer({
        FakeResponse(
            200,
            """{"name":"x/members/uid-1","fields":{"approved":{"booleanValue":true},"demo":{"booleanValue":true}}}""",
        )
    }) { _, repository ->
        assertTrue(repository.getOrCreateUser(authUser, congregation).getOrThrow().isDemo)
    }

    @Test
    fun `updateMember writes the demo flag with the access fields`() = runWithServer({ request ->
        val fields = request.body.substringAfter("\"fields\":")
        FakeResponse(200, """{"name":"x/members/uid-1","fields":$fields""")
    }) { server, repository ->
        val member = AppUser(uid = "uid-1", approved = true, congregation = congregation, isDemo = true)

        assertTrue(repository.updateMember(congregation, member).getOrThrow().isDemo)
        val update = server.requests.single()
        assertTrue(update.query.orEmpty().contains("updateMask.fieldPaths=demo"))
        assertTrue(update.body.contains(""""demo":{"booleanValue":true}"""))
    }

    @Test
    fun `getOrCreateUser creates an unapproved member without roles when the document is missing`() =
        runWithServer({ request ->
            if (request.method == "GET") {
                FakeResponse(404)
            } else {
                val fields = request.body.substringAfter("\"fields\":")
                FakeResponse(200, """{"name":"x/members/uid-1","fields":$fields""")
            }
        }) { server, repository ->
            val user = repository.getOrCreateUser(authUser, congregation).getOrThrow()

            assertEquals(
                AppUser(
                    uid = "uid-1",
                    email = "user@example.com",
                    approved = false,
                    congregation = congregation,
                ),
                user,
            )
            val create = server.requests.last()
            assertEquals("POST", create.method)
            assertEquals(membersPath, create.path)
            assertEquals("documentId=uid-1", create.query)
            assertTrue(create.body.contains(""""approved":{"booleanValue":false}"""))
            assertTrue(create.body.contains(""""demo":{"booleanValue":false}"""))
            assertTrue(create.body.contains(""""roles":{"arrayValue":{"values":[]}}"""))
            assertFalse(create.body.contains("\"role\""))
            assertFalse(create.body.contains("permissions"))
            assertTrue(create.body.contains(""""displayName":{"nullValue":null}"""))
            assertTrue(create.body.contains(""""hasAccount":{"booleanValue":true}"""))
            assertTrue(create.body.contains(""""gender":{"nullValue":null}"""))
            assertTrue(create.body.contains(""""appointment":{"stringValue":"NONE"}"""))
            assertTrue(create.body.contains(""""lastName":{"stringValue":""}"""))
            assertTrue(create.body.contains(""""isSpeaker":{"booleanValue":false}"""))
            assertTrue(create.body.contains(""""familyHeadId":{"nullValue":null}"""))
            assertTrue(create.body.contains(""""relationToHead":{"nullValue":null}"""))
            assertTrue(create.body.contains(""""serviceGroupId":{"nullValue":null}"""))
            assertTrue(create.body.contains(""""serviceGroupRole":{"nullValue":null}"""))
        }

    @Test
    fun `observeUser maps profile fields and the account flag`() = runWithServer({
        FakeResponse(
            200,
            """{"name":"x/members/uid-1","fields":{
                "hasAccount":{"booleanValue":false},
                "lastName":{"stringValue":"Muster"},
                "firstName":{"stringValue":"Max"},
                "gender":{"stringValue":"MALE"},
                "baptized":{"booleanValue":true},
                "appointment":{"stringValue":"ELDER"},
                "mobilePhone":{"stringValue":"0170 123"},
                "landlinePhone":{"stringValue":"030 456"},
                "isSpeaker":{"booleanValue":true},
                "talkNumbers":{"arrayValue":{"values":[{"integerValue":"12"},{"integerValue":"45"}]}},
                "familyHeadId":{"stringValue":"head-1"},
                "relationToHead":{"stringValue":"SPOUSE"},
                "serviceGroupId":{"stringValue":"g1"},
                "serviceGroupRole":{"stringValue":"ASSISTANT"},
                "street":{"stringValue":"Hauptstr. 1"},
                "postalCode":{"stringValue":"10115"},
                "city":{"stringValue":"Berlin"},
                "emergencyContacts":{"arrayValue":{"values":[
                    {"mapValue":{"fields":{"name":{"stringValue":"Anna"},"relation":{"stringValue":"Ehefrau"},
                        "phones":{"arrayValue":{"values":[{"stringValue":"0170 1"},{"stringValue":"030 2"}]}},
                        "city":{"stringValue":"Potsdam"}}}},
                    {"mapValue":{"fields":{"name":{"stringValue":"Ben"}}}}]}}}}""",
        )
    }) { _, repository ->
        val user = repository.observeUser(congregation, "uid-1").first()

        assertFalse(checkNotNull(user).hasAccount)
        assertEquals(
            MemberProfile(
                lastName = "Muster",
                firstName = "Max",
                gender = Gender.MALE,
                baptized = true,
                appointment = Appointment.ELDER,
                mobilePhone = "0170 123",
                landlinePhone = "030 456",
                isSpeaker = true,
                talkNumbers = listOf(12, 45),
                familyHeadId = "head-1",
                relationToHead = FamilyRelation.SPOUSE,
                serviceGroupId = "g1",
                serviceGroupRole = ServiceGroupRole.ASSISTANT,
                street = "Hauptstr. 1",
                postalCode = "10115",
                city = "Berlin",
                // Missing fields of a contact are empty.
                emergencyContacts = listOf(
                    EmergencyContact("Anna", "Ehefrau", listOf("0170 1", "030 2"), "Potsdam"),
                    EmergencyContact("Ben", "", emptyList()),
                ),
            ),
            user.profile,
        )
    }

    @Test
    fun `createMemberWithoutAccount lets firestore generate the id`() = runWithServer({ request ->
        val fields = request.body.substringAfter("\"fields\":")
        FakeResponse(200, """{"name":"x/members/generated-1","fields":$fields""")
    }) { server, repository ->
        val profile = MemberProfile(lastName = "Muster", firstName = "Lena", gender = Gender.FEMALE)

        val member = repository.createMemberWithoutAccount(congregation, profile).getOrThrow()

        assertEquals(
            AppUser(uid = "generated-1", congregation = congregation, hasAccount = false, profile = profile),
            member,
        )
        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals(membersPath, request.path)
        assertNull(request.query)
        assertTrue(request.body.contains(""""hasAccount":{"booleanValue":false}"""))
        assertTrue(request.body.contains(""""roles":{"arrayValue":{"values":[]}}"""))
        assertFalse(request.body.contains("permissions"))
        assertTrue(request.body.contains(""""email":{"nullValue":null}"""))
    }

    @Test
    fun `getOrCreateUser returns failure for http errors, missing names and missing sign in`() {
        runWithServer({ FakeResponse(500) }) { _, repository ->
            assertIs<IOException>(repository.getOrCreateUser(authUser, congregation).exceptionOrNull())
        }
        runWithServer({ FakeResponse(200, """{"fields":{}}""") }) { _, repository ->
            assertIs<IOException>(repository.getOrCreateUser(authUser, congregation).exceptionOrNull())
        }
        runWithServer({ FakeResponse(200) }, token = null) { server, repository ->
            assertIs<IllegalStateException>(repository.getOrCreateUser(authUser, congregation).exceptionOrNull())
            assertTrue(server.requests.isEmpty())
        }
    }

    @Test
    fun `observeUser maps unknown or missing values to safe defaults`() = runWithServer({
        FakeResponse(200, """{"name":"x/members/uid-1","fields":{"role":{"stringValue":"ADMIN"}}}""")
    }) { _, repository ->
        assertEquals(
            AppUser(uid = "uid-1", approved = false, congregation = congregation),
            repository.observeUser(congregation, "uid-1").first(),
        )
    }

    @Test
    fun `observeUser emits null when member document does not exist`() = runWithServer({
        FakeResponse(404)
    }) { _, repository ->
        assertNull(repository.observeUser(congregation, "uid-1").first())
    }

    @Test
    fun `isGlobalAdmin checks the admins collection`() {
        runWithServer({ FakeResponse(200, """{"name":"x/admins/uid-1"}""") }) { server, repository ->
            assertTrue(repository.isGlobalAdmin("uid-1").getOrThrow())
            assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}/admins/uid-1", server.requests.single().path)
        }
        runWithServer({ FakeResponse(404) }) { _, repository ->
            assertFalse(repository.isGlobalAdmin("uid-1").getOrThrow())
        }
        runWithServer({ FakeResponse(403) }) { _, repository ->
            assertIs<IOException>(repository.isGlobalAdmin("uid-1").exceptionOrNull())
        }
    }

    @Test
    fun `observeMembers lists the members of the congregation`() = runWithServer({
        FakeResponse(200, """{"documents":[${memberDocument(approved = false, roles = emptyList())}]}""")
    }) { server, repository ->
        val members = repository.observeMembers(congregation).first()

        assertEquals(listOf("uid-1"), members.map { it.uid })
        assertEquals(membersPath, server.requests.single().path)
    }

    @Test
    fun `observeMembers emits empty list for empty collections`() = runWithServer({
        FakeResponse(200, "{}")
    }) { _, repository ->
        assertTrue(repository.observeMembers(congregation).first().isEmpty())
    }

    @Test
    fun `updateMember patches only access fields of an existing member`() = runWithServer({
        FakeResponse(200, "{}")
    }) { server, repository ->
        val member =
            AppUser(
                uid = "uid-1",
                email = "ignored",
                approved = true,
                roles = setOf(CongregationRole.CONGREGATION_ADMIN),
            )

        assertEquals(member, repository.updateMember(congregation, member).getOrThrow())

        val request = server.requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("$membersPath/uid-1", request.path)
        assertEquals(
            "updateMask.fieldPaths=approved&updateMask.fieldPaths=roles&updateMask.fieldPaths=demo&currentDocument.exists=true",
            request.query,
        )
        assertFalse(request.body.contains("email"))
        assertTrue(
            request.body.contains(""""roles":{"arrayValue":{"values":[{"stringValue":"CONGREGATION_ADMIN"}]}}"""),
        )
        assertFalse(request.body.contains("permissions"))
    }

    @Test
    fun `unknown role names are ignored`() = runWithServer({
        FakeResponse(
            200,
            """{"name":"x/members/uid-1","fields":{
                "roles":{"arrayValue":{"values":[{"stringValue":"TASK_PLANNER"},{"stringValue":"BOSS"}]}}}}""",
        )
    }) { _, repository ->
        val user = checkNotNull(repository.observeUser(congregation, "uid-1").first())

        assertEquals(setOf(CongregationRole.TASK_PLANNER), user.roles)
    }

    @Test
    fun `a document without roles has no roles`() = runWithServer({
        FakeResponse(
            200,
            """{"name":"x/members/uid-1","fields":{"approved":{"booleanValue":true}}}""",
        )
    }) { _, repository ->
        assertEquals(emptySet(), checkNotNull(repository.observeUser(congregation, "uid-1").first()).roles)
    }

    @Test
    fun `updateMemberProfile patches only profile fields of an existing member`() = runWithServer({
        FakeResponse(200, "{}")
    }) { server, repository ->
        val member = AppUser(
            uid = "uid-1",
            approved = true,
            profile = MemberProfile(
                lastName = "Muster",
                gender = Gender.MALE,
                mobilePhone = "0170",
                isSpeaker = true,
                talkNumbers = listOf(7, 9),
                familyHeadId = "head-1",
                relationToHead = FamilyRelation.CHILD,
                serviceGroupId = "g1",
                serviceGroupRole = ServiceGroupRole.LEADER,
            ),
        )

        assertEquals(member, repository.updateMemberProfile(congregation, member).getOrThrow())

        val request = server.requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("$membersPath/uid-1", request.path)
        assertTrue(
            request.body.contains(
                """"talkNumbers":{"arrayValue":{"values":[{"integerValue":"7"},{"integerValue":"9"}]}}""",
            ),
        )
        assertEquals(
            (
                ownFields +
                    listOf(
                        "gender",
                        "baptized",
                        "appointment",
                        "isSpeaker",
                        "talkNumbers",
                        "familyHeadId",
                        "relationToHead",
                        "serviceGroupId",
                        "serviceGroupRole",
                    )
                )
                .joinToString("&") { "updateMask.fieldPaths=$it" } + "&currentDocument.exists=true",
            request.query,
        )
        assertFalse(request.body.contains("approved"))
        assertTrue(request.body.contains(""""gender":{"stringValue":"MALE"}"""))
        assertTrue(request.body.contains(""""mobilePhone":{"stringValue":"0170"}"""))
        assertTrue(request.body.contains(""""isSpeaker":{"booleanValue":true}"""))
        assertTrue(request.body.contains(""""familyHeadId":{"stringValue":"head-1"}"""))
        assertTrue(request.body.contains(""""relationToHead":{"stringValue":"CHILD"}"""))
        assertTrue(request.body.contains(""""serviceGroupId":{"stringValue":"g1"}"""))
        assertTrue(request.body.contains(""""serviceGroupRole":{"stringValue":"LEADER"}"""))
    }

    @Test
    fun `updateOwnProfile patches only the own contact fields of an existing member`() = runWithServer({
        FakeResponse(200, "{}")
    }) { server, repository ->
        val member = AppUser(
            uid = "uid-1",
            approved = true,
            profile = MemberProfile(
                lastName = "Muster",
                firstName = "Max",
                mobilePhone = "0170",
                isSpeaker = true,
                serviceGroupId = "g1",
                city = "Berlin",
                emergencyContacts = listOf(
                    EmergencyContact("Ben", "", listOf("030 2")),
                    EmergencyContact("Anna", "Ehefrau", listOf("0170 1"), city = "Potsdam"),
                ),
            ),
        )

        assertEquals(member, repository.updateOwnProfile(congregation, member).getOrThrow())

        val request = server.requests.single()
        assertEquals("PATCH", request.method)
        assertEquals("$membersPath/uid-1", request.path)
        assertEquals(
            ownFields.joinToString("&") { "updateMask.fieldPaths=$it" } + "&currentDocument.exists=true",
            request.query,
        )
        assertTrue(request.body.contains(""""lastName":{"stringValue":"Muster"}"""))
        assertTrue(request.body.contains(""""mobilePhone":{"stringValue":"0170"}"""))
        assertTrue(request.body.contains(""""city":{"stringValue":"Berlin"}"""))
        // An empty relation is left out; the rules allow it only as an optional field.
        assertTrue(
            request.body.contains(
                """"emergencyContacts":{"arrayValue":{"values":[{"mapValue":{"fields":""" +
                    """{"name":{"stringValue":"Ben"},""" +
                    """"phones":{"arrayValue":{"values":[{"stringValue":"030 2"}]}}}}},""" +
                    """{"mapValue":{"fields":{"name":{"stringValue":"Anna"},"relation":{"stringValue":"Ehefrau"},""" +
                    """"phones":{"arrayValue":{"values":[{"stringValue":"0170 1"}]}},""" +
                    """"city":{"stringValue":"Potsdam"}}}}]}}""",
            ),
        )
        assertFalse(request.body.contains("isSpeaker"))
        assertFalse(request.body.contains("serviceGroup"))
    }

    @Test
    fun `observeServiceGroupMembers filters by the group and ignores unknown roles`() = runWithServer({
        FakeResponse(
            200,
            """[{"document":{"name":"x/members/uid-1","fields":{"serviceGroupId":{"stringValue":"g1"},
                "serviceGroupRole":{"stringValue":"CAPTAIN"}}}},{"readTime":"2026-12-24T10:00:00Z"}]""",
        )
    }) { server, repository ->
        val member = repository.observeServiceGroupMembers(congregation, "g1").first().single()

        assertEquals("g1", member.profile.serviceGroupId)
        assertNull(member.profile.serviceGroupRole)
        val request = server.requests.single()
        assertEquals("POST", request.method)
        assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}/${congregation.documentPath}:runQuery", request.path)
        assertTrue(request.body.contains(""""from":[{"collectionId":"members"}]"""))
        assertTrue(
            request.body.contains(
                """"fieldFilter":{"field":{"fieldPath":"serviceGroupId"},"op":"EQUAL","value":{"stringValue":"g1"}}""",
            ),
        )
    }

    @Test
    fun `observeGlobalAdminProfile maps the admin document and is empty without one`() {
        val adminDocument = """
            {"name":"x/admins/uid-1","fields":{
              "lastName":{"stringValue":"Admin"},"firstName":{"stringValue":"Anna"},
              "mobilePhone":{"stringValue":"0170"},"landlinePhone":{"stringValue":"030 1"},
              "emails":{"arrayValue":{"values":[{"stringValue":"a@b.de"}]}}}}
        """.trimIndent()
        runWithServer({ FakeResponse(200, adminDocument) }) { server, repository ->
            assertEquals(
                MemberProfile(
                    lastName = "Admin",
                    firstName = "Anna",
                    mobilePhone = "0170",
                    landlinePhone = "030 1",
                    emails = listOf("a@b.de"),
                ),
                repository.observeGlobalAdminProfile("uid-1").first(),
            )
            assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}/admins/uid-1", server.requests.first().path)
        }
        runWithServer({ FakeResponse(200, """{"name":"x/admins/uid-1"}""") }) { _, repository ->
            assertEquals(MemberProfile(), repository.observeGlobalAdminProfile("uid-1").first())
        }
        runWithServer({ FakeResponse(404) }) { _, repository ->
            assertEquals(MemberProfile(), repository.observeGlobalAdminProfile("uid-1").first())
        }
    }

    @Test
    fun `updateGlobalAdminProfile patches only the five contact fields of an existing admin document`() =
        runWithServer({ FakeResponse(200, "{}") }) { server, repository ->
            val profile = MemberProfile(
                lastName = "Admin",
                firstName = "Anna",
                mobilePhone = "0170",
                emails = listOf("a@b.de"),
                street = "Hauptstr. 1",
                isSpeaker = true,
            )

            repository.updateGlobalAdminProfile("uid-1", profile).getOrThrow()

            val request = server.requests.single()
            assertEquals("PATCH", request.method)
            assertEquals("${FakeFirestoreRestServer.DOCUMENTS_PATH}/admins/uid-1", request.path)
            assertEquals(
                listOf("lastName", "firstName", "mobilePhone", "landlinePhone", "emails")
                    .joinToString("&") { "updateMask.fieldPaths=$it" } + "&currentDocument.exists=true",
                request.query,
            )
            assertTrue(request.body.contains(""""lastName":{"stringValue":"Admin"}"""))
            assertTrue(request.body.contains(""""landlinePhone":{"stringValue":""}"""))
            assertTrue(request.body.contains(""""emails":{"arrayValue":{"values":[{"stringValue":"a@b.de"}]}}"""))
            assertFalse(request.body.contains("street"))
            assertFalse(request.body.contains("isSpeaker"))
        }

    @Test
    fun `updateGlobalAdminProfile reports a rejected write`() {
        runWithServer({ FakeResponse(403) }) { _, repository ->
            assertIs<IOException>(repository.updateGlobalAdminProfile("uid-1", MemberProfile()).exceptionOrNull())
        }
    }

    @Test
    fun `removeMember deletes the member document and reports failures`() {
        runWithServer({ FakeResponse(200, "{}") }) { server, repository ->
            repository.removeMember(congregation, "uid-1").getOrThrow()
            assertEquals("DELETE", server.requests.single().method)
            assertEquals("$membersPath/uid-1", server.requests.single().path)
        }
        runWithServer({ FakeResponse(403) }) { _, repository ->
            assertIs<IOException>(repository.removeMember(congregation, "uid-1").exceptionOrNull())
        }
    }

    @Test
    fun `desktop factory creates rest repository with admin contacts`() {
        assertIs<AdminContactSyncingUserRepository>(createUserRepository())
    }

    private fun runWithServer(
        responder: (RecordedRequest) -> FakeResponse,
        token: String? = "token-123",
        block: suspend (FakeFirestoreRestServer, FirestoreRestUserRepository) -> Unit,
    ) {
        FakeFirestoreRestServer(responder).use { server ->
            withFirestoreRestConfig(server) {
                runBlocking { block(server, FirestoreRestUserRepository(idTokenProvider = { token })) }
            }
        }
    }

    private fun memberDocument(approved: Boolean, roles: List<String>, id: String = "uid-1"): String {
        val values = roles.joinToString(",") { """{"stringValue":"$it"}""" }
        return """{"name":"x/members/$id","fields":{
        "email":{"stringValue":"user@example.com"},
        "displayName":{"stringValue":"User"},
        "approved":{"booleanValue":$approved},
        "roles":{"arrayValue":{"values":[$values]}}}}"""
    }
}
