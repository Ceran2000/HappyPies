package pl.ceranka.happypies.ui.feature.material

import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType

data class MaterialMedia(val videos: List<MaterialVideo>, val photoUrls: List<String>) {
    val showMediaCard: Boolean get() = videos.isNotEmpty() || photoUrls.isNotEmpty()
    val showVideosSection: Boolean get() = videos.isNotEmpty()
    val showPhotosSection: Boolean get() = photoUrls.isNotEmpty()

    companion object {
        fun from(media: List<MediaItem>) = MaterialMedia(
            videos = media.filter { it.type == MediaType.VIDEO }.map { MaterialVideo(it.downloadUrl, it.sizeBytes) },
            photoUrls = media.filter { it.type == MediaType.PHOTO }.map { it.downloadUrl }
        )
    }
}

data class MaterialVideo(val downloadUrl: String, val sizeBytes: Long)