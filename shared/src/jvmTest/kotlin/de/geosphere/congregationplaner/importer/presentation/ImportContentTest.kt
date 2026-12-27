package de.geosphere.congregationplaner.importer.presentation

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import congregationplaner.shared.generated.resources.Res
import congregationplaner.shared.generated.resources.import_invalid_date
import congregationplaner.shared.generated.resources.import_label_slots
import de.geosphere.congregationplaner.importer.domain.model.ImportError
import de.geosphere.congregationplaner.importer.domain.model.ImportReport
import de.geosphere.congregationplaner.importer.domain.usecase.ImportSource
import de.geosphere.congregationplaner.importer.domain.usecase.PlanSummary
import de.geosphere.congregationplaner.importer.domain.usecase.PreparedImport
import de.geosphere.congregationplaner.presentation.text.UiText
import de.geosphere.congregationplaner.theming.PreviewThemeWrapper
import de.geosphere.congregationplaner.user.domain.repository.AppLanguage
import de.geosphere.congregationplaner.user.presentation.language.ProvideAppLocale
import kotlin.test.Test

@OptIn(ExperimentalTestApi::class)
class ImportContentTest {
    @Test
    fun `texts nested in other texts are translated too`() = runComposeUiTest {
        val prepared = PreparedImport(
            summaries = listOf(PlanSummary(Res.string.import_label_slots, 1, 2, 3)),
            errors = listOf(ImportError(17, UiText(Res.string.import_invalid_date, listOf("abc")))),
            warnings = emptyList(),
            run = { ImportReport() },
        )
        setContent {
            ProvideAppLocale(AppLanguage.ENGLISH.tag) {
                PreviewThemeWrapper {
                    ImportContent(
                        ImportUiState(step = ImportStep.Preview(PendingImport(ImportSource.SCHEDULE, prepared))),
                        ImportActions(),
                    )
                }
            }
        }

        onNodeWithText("Preview: Talk schedule").assertExists()
        onNodeWithText("Dates: 1 to create, 2 to update, 3 unchanged").assertExists()
        onNodeWithText("Row 17: Invalid date: abc").assertExists()
    }
}
