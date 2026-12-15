package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.organization.data.KeyValueStorage
import de.geosphere.congregationplaner.release.data.KeyValueLastSeenVersionRepository
import de.geosphere.congregationplaner.release.domain.model.AppRelease
import de.geosphere.congregationplaner.release.domain.model.AppVersion
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseNote
import de.geosphere.congregationplaner.release.domain.model.ReleaseNoteKind
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseHistoryUseCase
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseNoticeUseCase
import de.geosphere.congregationplaner.release.domain.usecase.MarkReleaseSeenUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

private class FakeLastSeen(var value: String? = null) : LastSeenVersionRepository {
    val saved = mutableListOf<String>()

    override fun get(): String? = value

    override fun save(version: String) {
        saved += version
        value = version
    }
}

private fun release(version: String, vararg texts: String) =
    AppRelease(version, "2026-12-15", texts.map { ReleaseNote(ReleaseNoteKind.NEW, it) })

private val releases = listOf(
    release("1.4.0", "Vier"),
    release("1.3.0", "Drei"),
    release("1.2.0", "Zwei"),
    release("1.1.0", "Eins"),
)

private fun build(
    version: String = "1.4.0",
    isDev: Boolean = false,
    isDebug: Boolean = false,
    list: List<AppRelease> = releases,
) = BuildInfo(version, isDev, isDebug, list)

class ReleaseNoticeUseCasesTest {
    @Test
    fun showsTheReleaseAfterTheLastSeenOne() {
        val notice = GetReleaseNoticeUseCase(build(), FakeLastSeen("1.3.0"))()
        assertEquals(listOf("1.4.0"), notice?.map { it.version })
    }

    @Test
    fun showsEverySkippedRelease() {
        val notice = GetReleaseNoticeUseCase(build(), FakeLastSeen("1.2.0"))()
        assertEquals(listOf("1.4.0", "1.3.0"), notice?.map { it.version })
    }

    @Test
    fun showsAllReleasesUpToTheCurrentOneWhenNothingIsStored() {
        val list = listOf(release("1.5.0", "Zukunft")) + releases
        val notice = GetReleaseNoticeUseCase(build(list = list), FakeLastSeen())()
        assertEquals(listOf("1.4.0", "1.3.0", "1.2.0", "1.1.0"), notice?.map { it.version })
    }

    @Test
    fun anUnreadableStoredValueCountsAsNothingStored() {
        val notice = GetReleaseNoticeUseCase(build(), FakeLastSeen("abc"))()
        assertEquals(4, notice?.size)
    }

    @Test
    fun noNoticeWhenTheCurrentReleaseWasSeen() {
        assertNull(GetReleaseNoticeUseCase(build(), FakeLastSeen("1.4.0"))())
    }

    @Test
    fun noNoticeAndNoSaveAfterADowngrade() {
        val lastSeen = FakeLastSeen("1.5.0")
        assertNull(GetReleaseNoticeUseCase(build(), lastSeen)())
        assertTrue(lastSeen.saved.isEmpty())
    }

    @Test
    fun devAndDebugBuildsNeverShowOrSave() {
        for (info in listOf(build("1.4.1-dev", isDev = true), build(isDebug = true))) {
            val lastSeen = FakeLastSeen()
            assertNull(GetReleaseNoticeUseCase(info, lastSeen)())
            MarkReleaseSeenUseCase(info, lastSeen)()
            assertTrue(lastSeen.saved.isEmpty())
        }
    }

    @Test
    fun releasesWithoutNotesShowNothingButAreStored() {
        val list = listOf(AppRelease("1.4.0", "2026-12-20", emptyList())) + releases.drop(1)
        val lastSeen = FakeLastSeen("1.3.0")
        assertNull(GetReleaseNoticeUseCase(build(list = list), lastSeen)())
        assertEquals(listOf("1.4.0"), lastSeen.saved)
    }

    @Test
    fun markSeenStoresTheCurrentVersion() {
        val lastSeen = FakeLastSeen("1.3.0")
        MarkReleaseSeenUseCase(build(), lastSeen)()
        assertEquals(listOf("1.4.0"), lastSeen.saved)
    }

    @Test
    fun historyIsEveryReleaseAsGenerated() {
        assertEquals(releases, GetReleaseHistoryUseCase(build())())
    }

    @Test
    fun appVersionParsesOnlyReleaseNumbers() {
        assertEquals(AppVersion(1, 4, 0), AppVersion.parse("1.4.0"))
        for (value in listOf("1.4.1-dev", "unreleased", "1.4", "x.y.z", "", null)) assertNull(AppVersion.parse(value))
        assertTrue(AppVersion(1, 10, 0) > AppVersion(1, 9, 0))
        assertTrue(AppVersion(2, 0, 0) > AppVersion(1, 99, 99))
    }

    @Test
    fun keyValueRepositoryStoresUnderItsKey() {
        val map = mutableMapOf<String, String>()
        val storage = object : KeyValueStorage {
            override fun getString(key: String) = map[key]

            override fun putString(key: String, value: String) {
                map[key] = value
            }

            override fun remove(key: String) {
                map.remove(key)
            }
        }
        val repository = KeyValueLastSeenVersionRepository(storage)
        assertNull(repository.get())
        repository.save("1.4.0")
        assertEquals("1.4.0", map["last_seen_version"])
        assertEquals("1.4.0", repository.get())
    }
}
