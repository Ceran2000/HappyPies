package pl.ceranka.happypies.ui.screen.trainer_material_details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.ui.util.toUserMessage

@OptIn(ExperimentalCoroutinesApi::class)
class TrainerMaterialDetailsViewModel(
    private val materialRepository: MaterialRepository,
    private val materialId: String
) : ViewModel() {

    private val log = Logger.withTag("TrainerMaterialDetails")

    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val updates = materialRepository.materialUpdates.filter { it == materialId }.map { }

    val uiState: StateFlow<TrainerMaterialDetailsUiState> = merge(retries, updates)
        .onStart { emit(Unit) }
        .flatMapLatest { load() }
        .stateIn(viewModelScope, SharingStarted.Lazily, TrainerMaterialDetailsUiState.Loading)

    private fun load(): Flow<TrainerMaterialDetailsUiState> =
        flow<TrainerMaterialDetailsUiState> {
            emit(TrainerMaterialDetailsUiState.ShowContent.from(materialRepository.getMaterial(materialId)))
        }
            .onStart { emit(TrainerMaterialDetailsUiState.Loading) }
            .catch { e ->
                log.e(e) { "Loading material $materialId failed" }
                emit(TrainerMaterialDetailsUiState.Error(e.toUserMessage()))
            }

    private val _deleteDialogState = MutableStateFlow(DeleteMaterialDialogUiState.IDLE)
    val deleteDialogState: StateFlow<DeleteMaterialDialogUiState> = _deleteDialogState.asStateFlow()

    private val _snackbarMessages = Channel<StringResource>(capacity = 1)
    val snackbarMessages: Flow<StringResource> = _snackbarMessages.receiveAsFlow()

    private val _materialDeleted = Channel<Unit>(capacity = 1)
    val materialDeleted: Flow<Unit> = _materialDeleted.receiveAsFlow()

    fun onRetryClick() {
        retries.tryEmit(Unit)
    }

    fun onDeleteClick() {
        _deleteDialogState.update { DeleteMaterialDialogUiState.CONFIRMING }
    }

    fun onDeleteDismiss() {
        _deleteDialogState.update { DeleteMaterialDialogUiState.IDLE }
    }

    fun onDeleteConfirmClick() {
        _deleteDialogState.update { DeleteMaterialDialogUiState.DELETING }
        viewModelScope.launch {
            try {
                materialRepository.deleteMaterial(materialId)
                _materialDeleted.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Deleting material $materialId failed" }
                _deleteDialogState.update { DeleteMaterialDialogUiState.IDLE }
                _snackbarMessages.send(e.toUserMessage())
            }
        }
    }
}