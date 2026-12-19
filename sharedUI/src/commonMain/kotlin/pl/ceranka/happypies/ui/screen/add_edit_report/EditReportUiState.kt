package pl.ceranka.happypies.ui.screen.add_edit_report

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState

sealed interface EditReportUiState {

    data object Loading : EditReportUiState

    data class LoadError(val message: StringResource) : EditReportUiState

    data class Editing(val form: MediaFormUiState) : EditReportUiState
}