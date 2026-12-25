package de.geosphere.congregationplaner.firestore

import de.geosphere.congregationplaner.congregation.data.FirestoreRestCongregationMetadataRepository
import de.geosphere.congregationplaner.congregation.data.congregationCollectionPath
import de.geosphere.congregationplaner.event.data.FirestoreRestEventTypeRepository
import de.geosphere.congregationplaner.event.data.FirestoreRestSpecialEventRepository
import de.geosphere.congregationplaner.event.data.eventTypesPath
import de.geosphere.congregationplaner.event.data.eventsPath
import de.geosphere.congregationplaner.event.domain.model.EventAudience
import de.geosphere.congregationplaner.notice.data.FirestoreRestTalkNoticeRepository
import de.geosphere.congregationplaner.notice.data.TALK_NOTICE_SETTINGS_ID
import de.geosphere.congregationplaner.organization.data.FirestoreRestOrgUnitRepository
import de.geosphere.congregationplaner.organization.domain.model.CongregationRef
import de.geosphere.congregationplaner.organization.domain.model.CountryRef
import de.geosphere.congregationplaner.organization.domain.model.OrgLevel
import de.geosphere.congregationplaner.talk.data.FirestoreRestExternalSpeakerDirectoryRepository
import de.geosphere.congregationplaner.talk.data.FirestoreRestSpeakerRequestRepository
import de.geosphere.congregationplaner.talk.data.FirestoreRestTalkCatalogRepository
import de.geosphere.congregationplaner.talk.data.FirestoreRestTalkPlanningSettingsRepository
import de.geosphere.congregationplaner.talk.data.FirestoreRestTalkScheduleRepository
import de.geosphere.congregationplaner.talk.data.FirestoreRestWeekEventRepository
import de.geosphere.congregationplaner.talk.data.WEEK_EVENT_ID_FIELD
import de.geosphere.congregationplaner.talk.data.externalCircuitsPath
import de.geosphere.congregationplaner.talk.data.externalCongregationsPath
import de.geosphere.congregationplaner.talk.data.settingsPath
import de.geosphere.congregationplaner.talk.data.talkCatalogPath
import de.geosphere.congregationplaner.talk.data.talkRequestsPath
import de.geosphere.congregationplaner.talk.data.talkSchedulePath
import de.geosphere.congregationplaner.talk.data.visitingSpeakersPath
import de.geosphere.congregationplaner.talk.data.weekEventsPath
import de.geosphere.congregationplaner.testing.FakeDesktopLiveSource
import de.geosphere.congregationplaner.user.data.ADMINS_COLLECTION_PATH
import de.geosphere.congregationplaner.user.data.FirestoreRestMessageTemplateRepository
import de.geosphere.congregationplaner.user.data.FirestoreRestServiceGroupRepository
import de.geosphere.congregationplaner.user.data.FirestoreRestUserRepository
import de.geosphere.congregationplaner.user.data.MESSAGE_TEMPLATES_DOCUMENT_ID
import de.geosphere.congregationplaner.user.data.memberSettingsPath
import de.geosphere.congregationplaner.user.data.serviceGroupsPath
import de.geosphere.congregationplaner.user.domain.model.MemberProfile
import de.geosphere.congregationplaner.user.domain.model.MessageTemplate
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals

/** With a live source every desktop query reads exactly the live query that corresponds to its REST query (CP-219). */
class DesktopLiveRepositoriesTest {
    private val congregation = CongregationRef("EMEA", "europe", "central-europe", "de", "609a", "berlin")
    private val country = CountryRef("EMEA", "europe", "central-europe", "de")
    private val token = { "token-123" }

    private fun source(id: String, vararg fields: Pair<String, Any?>) =
        FakeDesktopLiveSource(listOf(FirestoreRestDocument(id, restFields(mapOf(*fields)))))

    @Test
    fun `event types and special events`() = runBlocking {
        val types = source("t1", "name" to "Kongress")
        assertEquals(
            "Kongress",
            FirestoreRestEventTypeRepository(
                idTokenProvider = token,
                live = types,
            ).observeEventTypes(congregation).first().single().name,
        )
        assertEquals(listOf("collection ${congregation.eventTypesPath} null"), types.requests)

        val events = source("e1", "title" to "Besuch", "startDate" to "2026-12-06", "audience" to listOf("ALL"))
        val repository = FirestoreRestSpecialEventRepository(idTokenProvider = token, live = events)
        assertEquals("Besuch", repository.observeAll(congregation).first().single().title)
        repository.observeFor(congregation, setOf(EventAudience.ELDERS, EventAudience.ALL)).first()
        assertEquals(
            listOf(
                "collection ${congregation.eventsPath} null",
                "arrayContainsAny ${congregation.eventsPath} audience [ALL, ELDERS]",
            ),
            events.requests,
        )
    }

    @Test
    fun `settings documents of notice and planning`() = runBlocking {
        val notice = source(TALK_NOTICE_SETTINGS_ID, "title" to "Aushang")
        assertEquals(
            "Aushang",
            FirestoreRestTalkNoticeRepository(
                idTokenProvider = token,
                live = notice,
            ).observeSettings(congregation).first().title,
        )
        val planning = source("talkPlanning")
        FirestoreRestTalkPlanningSettingsRepository(
            idTokenProvider = token,
            live = planning,
        ).observe(congregation).first()
        assertEquals(listOf("collection ${congregation.settingsPath} null"), notice.requests)
        assertEquals(listOf("collection ${congregation.settingsPath} null"), planning.requests)
    }

    @Test
    fun `organization and congregations`() = runBlocking {
        val units = source("de", "name" to "Deutschland")
        val parents = listOf("EMEA", "europe", "central-europe")
        assertEquals(
            "Deutschland",
            FirestoreRestOrgUnitRepository(
                idTokenProvider = token,
                live = units,
            ).observe(OrgLevel.COUNTRY, parents).first().single().name,
        )
        assertEquals(listOf("collection ${OrgLevel.COUNTRY.collectionPath(parents)} null"), units.requests)

        val circuits = listOf("EMEA", "europe", "central-europe", "de", "609a")
        val congregations = source(
            "berlin",
            "name" to "Berlin",
            "midweek_meeting_time" to "19:00",
            "midweek_meeting_weekday" to 3L,
            "weekend_meeting_time" to "10:00",
            "weekend_meeting_weekday" to 7L,
        )
        assertEquals(
            "Berlin",
            FirestoreRestCongregationMetadataRepository(idTokenProvider = token, live = congregations)
                .observeAll(circuits).first().single().name,
        )
        assertEquals(listOf("collection ${congregationCollectionPath(circuits)} null"), congregations.requests)
    }

    @Test
    fun `talk reference data and requests`() = runBlocking {
        val talks = source("12", "versions" to listOf(mapOf("title" to "Gottes Wort")))
        assertEquals(
            "Gottes Wort",
            FirestoreRestTalkCatalogRepository(
                idTokenProvider = token,
                live = talks,
            ).observeTalks(country).first().single().versions.single().title,
        )
        val weekEvents = source("w1", "name" to "Kongress")
        assertEquals(
            "Kongress",
            FirestoreRestWeekEventRepository(
                idTokenProvider = token,
                live = weekEvents,
            ).observeWeekEvents(country).first().single().name,
        )
        val requests = source("r1")
        FirestoreRestSpeakerRequestRepository(
            idTokenProvider = token,
            live = requests,
        ).observeRequests(congregation).first()
        assertEquals(listOf("collection ${country.talkCatalogPath} null"), talks.requests)
        assertEquals(listOf("collection ${country.weekEventsPath} null"), weekEvents.requests)
        assertEquals(listOf("collection ${congregation.talkRequestsPath} null"), requests.requests)
    }

    @Test
    fun `external directory`() = runBlocking {
        val directory = source(
            "x1",
            "name" to "Nord",
            "circuitId" to "x0",
            "congregationId" to "x1",
            "lastName" to "Muster",
        )
        val repository = FirestoreRestExternalSpeakerDirectoryRepository(idTokenProvider = token, live = directory)
        assertEquals("Nord", repository.observeCircuits(congregation).first().single().name)
        assertEquals("x0", repository.observeCongregations(congregation).first().single().circuitId)
        assertEquals("Muster", repository.observeSpeakers(congregation).first().single().lastName)
        assertEquals(
            listOf(
                "collection ${congregation.externalCircuitsPath} null",
                "collection ${congregation.externalCongregationsPath} null",
                "collection ${congregation.visitingSpeakersPath} null",
            ),
            directory.requests,
        )
    }

    @Test
    fun `week event slots use the not null filter and come sorted by day`() = runBlocking {
        val slots = FakeDesktopLiveSource(
            listOf(
                FirestoreRestDocument("2026-12-06", restFields(mapOf("time" to "10:00", WEEK_EVENT_ID_FIELD to "a"))),
                FirestoreRestDocument("2026-03-01", restFields(mapOf("time" to "10:00", WEEK_EVENT_ID_FIELD to "b"))),
            ),
        )
        val result = FirestoreRestTalkScheduleRepository(idTokenProvider = token, live = slots)
            .observeWeekEventSlots(congregation).first()

        assertEquals(listOf("2026-03-01", "2026-12-06"), result.map { it.date.toString() })
        assertEquals(listOf("notNull ${congregation.talkSchedulePath} $WEEK_EVENT_ID_FIELD"), slots.requests)
    }

    @Test
    fun `members user admin profile and templates`() = runBlocking {
        val members = source("u1", "approved" to true, "lastName" to "Muster")
        val users = FirestoreRestUserRepository(idTokenProvider = token, live = members)
        assertEquals("u1", users.observeMembers(congregation).first().single().uid)
        assertEquals("u1", users.observeUser(congregation, "u1").first()?.uid)
        assertEquals(
            MemberProfile(),
            FirestoreRestUserRepository(idTokenProvider = token, live = FakeDesktopLiveSource())
                .observeGlobalAdminProfile("a1").first(),
        )
        assertEquals(
            listOf("collection ${congregation.membersPath} null", "document ${congregation.membersPath} u1"),
            members.requests,
        )

        val templates = source(
            MESSAGE_TEMPLATES_DOCUMENT_ID,
            "templates" to listOf(mapOf("name" to "Anfrage", "text" to "Hallo")),
        )
        assertEquals(
            listOf(MessageTemplate("Anfrage", "Hallo")),
            FirestoreRestMessageTemplateRepository(
                idTokenProvider = token,
                live = templates,
            ).observeTemplates(congregation, "u1").first(),
        )
        assertEquals(
            listOf("document ${congregation.memberSettingsPath("u1")} $MESSAGE_TEMPLATES_DOCUMENT_ID"),
            templates.requests,
        )
    }

    @Test
    fun `service groups and their members`() = runBlocking {
        val groups = source("g1", "name" to "Gruppe Nord")
        val repository = FirestoreRestServiceGroupRepository(idTokenProvider = token, live = groups)
        assertEquals("Gruppe Nord", repository.observeServiceGroups(congregation).first().single().name)
        assertEquals("Gruppe Nord", repository.observeServiceGroup(congregation, "g1").first()?.name)
        assertEquals(
            listOf(
                "collection ${congregation.serviceGroupsPath} null",
                "document ${congregation.serviceGroupsPath} g1",
            ),
            groups.requests,
        )

        val members = source("u1", "serviceGroupId" to "g1")
        val users = FirestoreRestUserRepository(idTokenProvider = token, live = members)
        assertEquals("u1", users.observeServiceGroupMembers(congregation, "g1").first().single().uid)
        assertEquals(listOf("equalTo ${congregation.membersPath} serviceGroupId g1"), members.requests)
    }

    @Test
    fun `the admin profile reads the admins document`() = runBlocking {
        val admin = FakeDesktopLiveSource()
        FirestoreRestUserRepository(idTokenProvider = token, live = admin).observeGlobalAdminProfile("a1").first()
        assertEquals(listOf("document $ADMINS_COLLECTION_PATH a1"), admin.requests)
    }
}
