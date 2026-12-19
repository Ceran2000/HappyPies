package pl.ceranka.happypies.ui.screen.trainer_materials

import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.material.MaterialEntry
import pl.ceranka.happypies.ui.feature.material.MediaCount
import pl.ceranka.happypies.ui.feature.material.mediaCounts

sealed interface MaterialListItem {
    val id: String

    data class Readable(
        override val id: String,
        val title: String,
        val description: String?,
        val mediaCounts: List<MediaCount>,
        val clientCount: Int
    ) : MaterialListItem {
        val showMediaSummary: Boolean get() = mediaCounts.isNotEmpty()
        val showNoAccessLabel: Boolean get() = clientCount == 0

        companion object {
            fun from(material: Material) = Readable(
                id = material.id,
                title = material.title,
                description = material.description,
                mediaCounts = material.media.mediaCounts(),
                clientCount = material.clientIds.size
            )
        }
    }

    data class Unreadable(override val id: String) : MaterialListItem

    companion object {
        fun from(entry: MaterialEntry): MaterialListItem = when (entry) {
            is MaterialEntry.Readable -> Readable.from(entry.material)
            is MaterialEntry.Unreadable -> Unreadable(entry.id)
        }
    }
}