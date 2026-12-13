package pl.ceranka.happypies.ui.screen.material_access

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.client.ClientRepository
import pl.ceranka.happypies.data.material.Material
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.ui.component.material_access.ClientAccessSelection
import pl.ceranka.happypies.ui.component.material_access.ClientAccessUiState
import pl.ceranka.happypies.ui.common.toUserMessage

class MaterialAccessViewModel(
    private val materialRepository: MaterialRepository,
    clientRepository: ClientRepository,
    private val materialId: String
) : ViewModel() {

    private val log = Logger.withTag("MaterialAccess")

    private val selection = ClientAccessSelection(viewModelScope, clientRepository)
    private val loadStatus = MutableStateFlow<LoadStatus>(LoadStatus.Loading)
    private val isSaving = MutableStateFlow(false)

    val uiState: StateFlow<MaterialAccessUiState> = combine(loadStatus, selection.state, isSaving) { status, clients, saving ->
        toUiState(status, clients, saving)
    }.stateIn(viewModelScope, SharingStarted.Eagerly, MaterialAccessUiState.Loading)

    private val _snackbarMessages = Channel<StringResource>(capacity = 1)
    val snackbarMessages: Flow<StringResource> = _snackbarMessages.receiveAsFlow()

    private val _closed = Channel<Unit>(capacity = 1)
    val closed: Flow<Unit> = _closed.receiveAsFlow()

    fun onClientClick(clientId: String) {
        selection.toggle(clientId)
    }

    fun onSelectAllClick() {
        selection.toggleAll()
    }

    fun onRetryClick() {
        loadMaterial()
    }

    fun onDoneClick() {
        val material = when (val status = loadStatus.value) {
            is LoadStatus.Loaded -> status.material
            LoadStatus.Loading, is LoadStatus.Failed -> return
        }
        if (!selection.differsFrom(material.clientIds)) {
            _closed.trySend(Unit)
            return
        }
        updateAccess()
    }

    private fun updateAccess() {
        isSaving.update { true }
        viewModelScope.launch {
            try {
                materialRepository.updateMaterialAccess(materialId, selection.selectedIds)
                _closed.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving access to material $materialId failed" }
                isSaving.update { false }
                _snackbarMessages.send(e.toUserMessage())
            }
        }
    }

    private fun loadMaterial() {
        loadStatus.update { LoadStatus.Loading }
        viewModelScope.launch {
            try {
                val material = materialRepository.getMaterial(materialId)
                selection.load(material.trainerId, material.clientIds)
                loadStatus.update { LoadStatus.Loaded(material) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading material $materialId for access failed" }
                loadStatus.update { LoadStatus.Failed(e.toUserMessage()) }
            }
        }
    }

    init {
        loadMaterial()
    }
}

private sealed interface LoadStatus {
    data object Loading : LoadStatus
    data class Failed(val message: StringResource) : LoadStatus
    data class Loaded(val material: Material) : LoadStatus
}

private fun toUiState(status: LoadStatus, clients: ClientAccessUiState, isSaving: Boolean): MaterialAccessUiState = when (status) {
    LoadStatus.Loading -> MaterialAccessUiState.Loading
    is LoadStatus.Failed -> MaterialAccessUiState.LoadError(status.message)
    is LoadStatus.Loaded -> when (clients) {
        ClientAccessUiState.Loading -> MaterialAccessUiState.Loading
        is ClientAccessUiState.LoadError -> MaterialAccessUiState.LoadError(clients.message)
        is ClientAccessUiState.ShowContent -> MaterialAccessUiState.ShowContent(status.material.title, clients, isSaving)
    }
}