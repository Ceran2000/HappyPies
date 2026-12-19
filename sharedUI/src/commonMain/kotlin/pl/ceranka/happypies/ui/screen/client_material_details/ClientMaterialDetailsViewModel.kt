package pl.ceranka.happypies.ui.screen.client_material_details

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.datetime.TimeZone
import pl.ceranka.happypies.data.material.MaterialRepository
import pl.ceranka.happypies.ui.util.toUserMessage

@OptIn(ExperimentalCoroutinesApi::class)
class ClientMaterialDetailsViewModel(
    private val materialRepository: MaterialRepository,
    private val materialId: String,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) : ViewModel() {

    private val log = Logger.withTag("ClientMaterialDetails")

    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val uiState: StateFlow<ClientMaterialDetailsUiState> = retries
        .onStart { emit(Unit) }
        .flatMapLatest { load() }
        .stateIn(viewModelScope, SharingStarted.Lazily, ClientMaterialDetailsUiState.Loading)

    private fun load(): Flow<ClientMaterialDetailsUiState> =
        flow<ClientMaterialDetailsUiState> {
            emit(ClientMaterialDetailsUiState.ShowContent.from(materialRepository.getMaterial(materialId), timeZone))
        }
            .onStart { emit(ClientMaterialDetailsUiState.Loading) }
            .catch { e ->
                log.e(e) { "Loading material $materialId failed" }
                emit(ClientMaterialDetailsUiState.Error(e.toUserMessage()))
            }

    fun onRetryClick() {
        retries.tryEmit(Unit)
    }
}