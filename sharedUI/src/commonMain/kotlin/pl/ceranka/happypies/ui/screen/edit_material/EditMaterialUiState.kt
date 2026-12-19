package pl.ceranka.happypies.ui.screen.edit_material

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.ui.feature.media_form.MediaFormUiState

sealed interface EditMaterialUiState {

    data object Loading : EditMaterialUiState

    data class LoadError(val message: StringResource) : EditMaterialUiState

    data class Editing(val form: MediaFormUiState) : EditMaterialUiState
}