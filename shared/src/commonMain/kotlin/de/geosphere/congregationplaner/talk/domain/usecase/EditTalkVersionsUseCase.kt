package de.geosphere.congregationplaner.talk.domain.usecase

import de.geosphere.congregationplaner.talk.domain.model.Talk
import de.geosphere.congregationplaner.talk.domain.model.TalkVersion
import dev.zacsweers.metro.Inject
import kotlinx.datetime.LocalDate

/** A change to the title versions of a talk; [index] is the position in the list. */
sealed interface TalkVersionEdit {
    /** New version from [date], prefilled with the title of the last version. */
    data class Add(val date: LocalDate) : TalkVersionEdit

    data class Change(val index: Int, val version: TalkVersion) : TalkVersionEdit

    data class Remove(val index: Int) : TalkVersionEdit
}

/** Applies a [TalkVersionEdit]; 1 to [Talk.MAX_VERSIONS] versions remain. */
@Inject
class EditTalkVersionsUseCase {
    operator fun invoke(versions: List<TalkVersion>, edit: TalkVersionEdit): List<TalkVersion> = when (edit) {
        is TalkVersionEdit.Add -> if (canAdd(versions)) versions + newVersion(versions, edit.date) else versions
        is TalkVersionEdit.Change ->
            versions.mapIndexed { i, current -> if (i == edit.index) edit.version else current }
        is TalkVersionEdit.Remove ->
            if (canRemove(versions)) versions.filterIndexed { i, _ -> i != edit.index } else versions
    }

    private fun newVersion(versions: List<TalkVersion>, date: LocalDate) =
        TalkVersion(versions.lastOrNull()?.title.orEmpty(), validFrom = date)

    fun canAdd(versions: List<TalkVersion>): Boolean = versions.size < Talk.MAX_VERSIONS

    fun canRemove(versions: List<TalkVersion>): Boolean = versions.size > 1
}
