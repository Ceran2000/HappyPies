package pl.ceranka.happypies.data.material

import pl.ceranka.happypies.data.media.MediaItem

data class Material(
    val id: String,
    val trainerId: String,
    val title: String,
    val description: String?,
    val media: List<MediaItem>,
    val clientIds: List<String>,
    val createdAt: Long,
    val updatedAt: Long
)

data class NewMaterial(
    val trainerId: String,
    val title: String,
    val description: String?,
    val media: List<MediaItem>,
    val clientIds: List<String>
)