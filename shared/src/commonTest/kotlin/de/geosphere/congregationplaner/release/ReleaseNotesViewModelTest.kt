package de.geosphere.congregationplaner.release

import de.geosphere.congregationplaner.release.domain.model.AppRelease
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseNote
import de.geosphere.congregationplaner.release.domain.model.ReleaseNoteKind
import de.geosphere.congregationplaner.release.domain.repository.LastSeenVersionRepository
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseHistoryUseCase
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseNoticeUseCase
import de.geosphere.congregationplaner.release.domain.usecase.MarkReleaseSeenUseCase
import de.geosphere.congregationplaner.release.presentation.ReleaseNotesViewModel
import de.geosphere.congregationplaner.release.presentation.ReleaseSection
import de.geosphere.congregationplaner.release.presentation.releaseSection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ReleaseNotesViewModelTest {
    private class Stored(var value: String?) : LastSeenVersionRepository {
        override fun get() = value

        override fun save(version: String) {
            value = version
        }
    }

    private val build = BuildInfo(
        "1.4.0",
        isDev = false,
        isDebug = false,
        releases = listOf(
            AppRelease(
                "1.4.0",
                "2026-12-20",
                listOf(ReleaseNote(ReleaseNoteKind.FIXED, "Behoben A"), ReleaseNote(ReleaseNoteKind.NEW, "Neu B")),
            ),
            AppRelease("1.3.0", "2026-12-01", emptyList()),
        ),
    )

    private fun viewModel(stored: Stored) = ReleaseNotesViewModel(
        GetReleaseNoticeUseCase(build, stored),
        MarkReleaseSeenUseCase(build, stored),
        GetReleaseHistoryUseCase(build),
        build,
    )

    @Test
    fun startsWithVersionNoticeAndHistory() {
        val state = viewModel(Stored("1.3.0")).state.value
        assertEquals("Version 1.4.0", state.versionLabel)
        assertEquals("Neu in Version 1.4.0", state.noticeTitle)
        assertEquals(listOf("Version 1.4.0 · 20.12.2026"), state.notice?.map { it.title })
        assertEquals(listOf("Version 1.4.0 · 20.12.2026", "Version 1.3.0 · 01.12.2026"), state.history.map { it.title })
        assertFalse(state.showHistory)
    }

    @Test
    fun dismissNoticeHidesItAndStoresTheVersion() {
        val stored = Stored("1.3.0")
        val viewModel = viewModel(stored)
        viewModel.dismissNotice()
        assertNull(viewModel.state.value.notice)
        assertEquals("1.4.0", stored.value)
    }

    @Test
    fun historyOpensAndCloses() {
        val viewModel = viewModel(Stored("1.4.0"))
        viewModel.openHistory()
        assertTrue(viewModel.state.value.showHistory)
        viewModel.closeHistory()
        assertFalse(viewModel.state.value.showHistory)
    }

    @Test
    fun sectionsSplitNewAndFixedAndNameUnreleasedAndEmptyReleases() {
        assertEquals(
            ReleaseSection("Version 1.4.0 · 20.12.2026", listOf("Neu B"), listOf("Behoben A")),
            releaseSection(build.releases[0]),
        )
        val empty = releaseSection(build.releases[1])
        assertTrue(empty.isInternalOnly)
        assertEquals("Noch nicht veröffentlicht", releaseSection(AppRelease("unreleased", null, emptyList())).title)
    }
}
