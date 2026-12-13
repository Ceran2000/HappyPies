package pl.ceranka.happypies.ui.screen.material_details

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.media.MediaType

sealed interface MaterialDetailsUiState {

    data object Loading : MaterialDetailsUiState

    data class Error(val message: StringResource) : MaterialDetailsUiState

    data class ShowContent(
        val title: String,
        val description: String?,
        val videos: List<MaterialVideo>,
        val photoUrls: List<String>,
        val clientCount: Int
    ) : MaterialDetailsUiState {
        val showMediaCard: Boolean get() = videos.isNotEmpty() || photoUrls.isNotEmpty()
        val showVideosSection: Boolean get() = videos.isNotEmpty()
        val showPhotosSection: Boolean get() = photoUrls.isNotEmpty()
        val showNoAccessLabel: Boolean get() = clientCount == 0

        companion object {
            fun from(material: Material) = ShowContent(
                title = material.title,
                description = material.description,
                videos = material.media.filter { it.type == MediaType.VIDEO }.map { MaterialVideo(it.downloadUrl, it.sizeBytes) },
                photoUrls = material.media.filter { it.type == MediaType.PHOTO }.map { it.downloadUrl },
                clientCount = material.clientIds.size
            )
        }
    }
}

data class MaterialVideo(val downloadUrl: String, val sizeBytes: Long)