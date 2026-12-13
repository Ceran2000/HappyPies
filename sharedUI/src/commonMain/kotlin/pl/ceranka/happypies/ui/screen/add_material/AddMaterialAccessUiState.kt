package pl.ceranka.happypies.ui.screen.add_material

import pl.ceranka.happypies.ui.component.material_access.ClientAccessUiState

data class AddMaterialAccessUiState(
    val clientCount: Int,
    val showPicker: Boolean,
    val picker: ClientAccessUiState
) {
    val showNoAccessLabel: Boolean get() = clientCount == 0

    companion object {
        val INITIAL = AddMaterialAccessUiState(clientCount = 0, showPicker = false, picker = ClientAccessUiState.Loading)
    }
}