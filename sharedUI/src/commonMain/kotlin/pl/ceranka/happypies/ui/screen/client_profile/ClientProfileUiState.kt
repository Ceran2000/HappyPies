package pl.ceranka.happypies.ui.screen.client_profile

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_profile_dog_name_required
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.client.Client

sealed interface ClientProfileUiState {

    data object Loading : ClientProfileUiState

    data class Error(val message: StringResource) : ClientProfileUiState

    data class ShowContent(
        private val client: Client,
        val dogRows: List<DogRow>,
        val isSaving: Boolean,
        val showValidationErrors: Boolean
    ) : ClientProfileUiState {
        val name: String get() = client.name
        val email: String get() = client.email
        val hasChanges: Boolean get() = dogRows.toDogs() != client.dogs
        val saveButtonEnabled: Boolean get() = hasChanges && !isSaving
        val showSaveProgress: Boolean get() = isSaving

        fun nameErrorMessage(row: DogRow): StringResource? =
            if (showValidationErrors && row.missingName) Res.string.client_profile_dog_name_required else null
    }
}