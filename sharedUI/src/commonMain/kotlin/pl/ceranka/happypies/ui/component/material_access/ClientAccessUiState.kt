package pl.ceranka.happypies.ui.component.material_access

import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.client.Client

sealed interface ClientAccessUiState {

    data object Loading : ClientAccessUiState

    data class LoadError(val message: StringResource) : ClientAccessUiState

    data class ShowContent(val clients: List<ClientOption>) : ClientAccessUiState {
        val selectedCount: Int get() = clients.count { it.selected }
        val totalCount: Int get() = clients.size
        val allSelected: Boolean get() = clients.isNotEmpty() && clients.all { it.selected }
        val showEmptyMessage: Boolean get() = clients.isEmpty()
    }
}

data class ClientOption(val id: String, val name: String, val dogNames: String, val selected: Boolean) {
    val showDogNames: Boolean get() = dogNames.isNotEmpty()

    companion object {
        fun from(client: Client, selected: Boolean) = ClientOption(
            id = client.id,
            name = client.name,
            dogNames = client.dogs.joinToString(" · ") { it.name },
            selected = selected
        )
    }
}