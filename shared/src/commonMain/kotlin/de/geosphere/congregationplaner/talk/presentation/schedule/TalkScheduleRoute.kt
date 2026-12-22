package de.geosphere.congregationplaner.talk.presentation.schedule

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import de.geosphere.congregationplaner.presentation.components.rememberScopedViewModel
import de.geosphere.congregationplaner.talk.di.TalkScheduleGraph
import de.geosphere.congregationplaner.user.domain.model.AppUser
import dev.zacsweers.metro.createGraph
import kotlinx.datetime.LocalDate

@Composable
internal fun TalkScheduleRoute(
    currentUser: AppUser,
    onOpenHistory: (Int) -> Unit = {},
    onOpenSpeaker: (String) -> Unit = {},
    focusDate: LocalDate? = null,
    onOpenRequest: (String) -> Unit = {},
) {
    val viewModel = rememberScopedViewModel { createGraph<TalkScheduleGraph>().talkScheduleViewModel }
    LaunchedEffect(viewModel, currentUser) { viewModel.onCurrentUserChanged(currentUser) }
    // Ein Sprung von der Startseite zeigt den Termin an diesem Tag.
    LaunchedEffect(viewModel, focusDate) { focusDate?.let(viewModel::showDate) }
    TalkScheduleScreen(
        viewModel,
        onOpenHistory = onOpenHistory,
        onOpenSpeaker = onOpenSpeaker,
        onOpenRequest = onOpenRequest,
    )
}
