package pl.ceranka.happypies.ui.feature.material

import pl.ceranka.happypies.data.media.MediaItem
import pl.ceranka.happypies.data.media.MediaType

data class MediaCount(val type: MediaType, val count: Int)

fun List<MediaItem>.mediaCounts(): List<MediaCount> = listOf(MediaType.VIDEO, MediaType.PHOTO)
    .map { type -> MediaCount(type, count { it.type == type }) }
    .filter { it.count > 0 }