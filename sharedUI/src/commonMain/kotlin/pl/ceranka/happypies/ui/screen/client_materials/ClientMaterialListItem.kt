package pl.ceranka.happypies.ui.screen.client_materials

import pl.ceranka.happypies.data.material.MaterialEntry
import pl.ceranka.happypies.ui.feature.material.MediaCount
import pl.ceranka.happypies.ui.feature.material.mediaCounts

sealed interface ClientMaterialListItem {
    val id: String

    data class Readable(
        override val id: String,
        val title: String,
        val description: String?,
        val mediaCounts: List<MediaCount>
    ) : ClientMaterialListItem {
        val showMediaSummary: Boolean get() = mediaCounts.isNotEmpty()
    }

    data class Unreadable(override val id: String) : ClientMaterialListItem

    companion object {
        fun from(entry: MaterialEntry): ClientMaterialListItem = when (entry) {
            is MaterialEntry.Readable -> Readable(
                id = entry.material.id,
                title = entry.material.title,
                description = entry.material.description,
                mediaCounts = entry.material.media.mediaCounts()
            )
            is MaterialEntry.Unreadable -> Unreadable(entry.id)
        }
    }
}