package pl.ceranka.happypies.ui.screen.material_access

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.ui.component.material_access.ClientAccessUiState

sealed interface MaterialAccessUiState {

    data object Loading : MaterialAccessUiState

    data class LoadError(val message: StringResource) : MaterialAccessUiState

    data class ShowContent(
        val materialTitle: String,
        val clients: ClientAccessUiState.ShowContent,
        val isSaving: Boolean
    ) : MaterialAccessUiState {
        val doneButtonEnabled: Boolean get() = !isSaving
    }
}