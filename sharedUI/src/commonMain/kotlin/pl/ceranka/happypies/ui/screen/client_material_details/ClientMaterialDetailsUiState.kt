package pl.ceranka.happypies.ui.screen.client_material_details

import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.ui.feature.material.MaterialMedia
import pl.ceranka.happypies.ui.util.formatDate

sealed interface ClientMaterialDetailsUiState {

    data object Loading : ClientMaterialDetailsUiState

    data class Error(val message: StringResource) : ClientMaterialDetailsUiState

    data class ShowContent(
        val title: String,
        val description: String?,
        val media: MaterialMedia,
        val addedDate: String
    ) : ClientMaterialDetailsUiState {

        companion object {
            fun from(material: Material, timeZone: TimeZone) = ShowContent(
                title = material.title,
                description = material.description,
                media = MaterialMedia.from(material.media),
                addedDate = formatDate(material.createdAt, timeZone)
            )
        }
    }
}