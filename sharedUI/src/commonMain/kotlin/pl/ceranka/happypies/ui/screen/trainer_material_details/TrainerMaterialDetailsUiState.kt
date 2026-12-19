package pl.ceranka.happypies.ui.screen.trainer_material_details

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.ui.feature.material.MaterialMedia

sealed interface TrainerMaterialDetailsUiState {

    data object Loading : TrainerMaterialDetailsUiState

    data class Error(val message: StringResource) : TrainerMaterialDetailsUiState

    data class ShowContent(
        val title: String,
        val description: String?,
        val media: MaterialMedia,
        val clientCount: Int
    ) : TrainerMaterialDetailsUiState {
        val showNoAccessLabel: Boolean get() = clientCount == 0

        companion object {
            fun from(material: Material) = ShowContent(
                title = material.title,
                description = material.description,
                media = MaterialMedia.from(material.media),
                clientCount = material.clientIds.size
            )
        }
    }
}