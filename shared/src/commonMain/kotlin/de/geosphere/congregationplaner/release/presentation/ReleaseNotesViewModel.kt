package de.geosphere.congregationplaner.release.presentation

import androidx.lifecycle.ViewModel
import de.geosphere.congregationplaner.release.domain.model.AppRelease
import de.geosphere.congregationplaner.release.domain.model.BuildInfo
import de.geosphere.congregationplaner.release.domain.model.ReleaseNoteKind
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseHistoryUseCase
import de.geosphere.congregationplaner.release.domain.usecase.GetReleaseNoticeUseCase
import de.geosphere.congregationplaner.release.domain.usecase.MarkReleaseSeenUseCase
import dev.zacsweers.metro.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** One release as shown: heading plus its notes; no notes at all reads "Nur interne Verbesserungen." */
data class ReleaseSection(val title: String, val newNotes: List<String>, val fixedNotes: List<String>) {
    val isInternalOnly: Boolean get() = newNotes.isEmpty() && fixedNotes.isEmpty()
}

data class ReleaseNotesUiState(
    val versionLabel: String,
    val noticeTitle: String,
    val notice: List<ReleaseSection>?,
    val showHistory: Boolean,
    val history: List<ReleaseSection>,
)

fun releaseSection(release: AppRelease): ReleaseSection {
    val title = release.date?.split('-')?.let { (year, month, day) -> "Version ${release.version} · $day.$month.$year" }
        ?: "Noch nicht veröffentlicht"
    val (new, fixed) = release.notes.partition { it.kind == ReleaseNoteKind.NEW }
    return ReleaseSection(title, new.map { it.text }, fixed.map { it.text })
}

/** Version line and "Was ist neu" in the settings, and the notice after an update on the home page. */
@Inject
class ReleaseNotesViewModel(
    getNotice: GetReleaseNoticeUseCase,
    private val markSeen: MarkReleaseSeenUseCase,
    getHistory: GetReleaseHistoryUseCase,
    build: BuildInfo,
) : ViewModel() {
    private val mutableState = MutableStateFlow(
        ReleaseNotesUiState(
            versionLabel = "Version ${build.version}",
            noticeTitle = "Neu in Version ${build.version}",
            notice = getNotice()?.map(::releaseSection),
            showHistory = false,
            history = getHistory().map(::releaseSection),
        ),
    )
    val state: StateFlow<ReleaseNotesUiState> = mutableState.asStateFlow()

    fun dismissNotice() {
        markSeen()
        mutableState.update { it.copy(notice = null) }
    }

    fun openHistory() = mutableState.update { it.copy(showHistory = true) }

    fun closeHistory() = mutableState.update { it.copy(showHistory = false) }
}
