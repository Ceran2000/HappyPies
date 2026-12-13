package pl.ceranka.happypies.ui.screen.material_details

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.ui.feature.material.MaterialMedia

sealed interface MaterialDetailsUiState {

    data object Loading : MaterialDetailsUiState

    data class Error(val message: StringResource) : MaterialDetailsUiState

    data class ShowContent(
        val title: String,
        val description: String?,
        val media: MaterialMedia,
        val clientCount: Int
    ) : MaterialDetailsUiState {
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