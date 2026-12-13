package pl.ceranka.happypies.ui.component.material_access

import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.client.Client
import pl.ceranka.happypies.data.client.ClientRepository
import pl.ceranka.happypies.ui.common.toUserMessage

class ClientAccessSelection(
    private val scope: CoroutineScope,
    private val clientRepository: ClientRepository
) {
    private val log = Logger.withTag("ClientAccess")

    private val loadStatus = MutableStateFlow<LoadStatus>(LoadStatus.Loading)
    private val selected = MutableStateFlow(emptySet<String>())
    private var loadJob: Job? = null

    val state: Flow<ClientAccessUiState> = combine(loadStatus, selected) { status, ids -> toUiState(status, ids) }

    /** The selected clients in list order; ids of clients no longer on the list are dropped. */
    val selectedIds: List<String> get() = loadedClients().map { it.id }.filter { it in selected.value }

    /** Loads the trainer's clients and selects [initiallySelected]; those come first on the list. */
    fun load(trainerId: String, initiallySelected: Collection<String>) {
        loadJob?.cancel()
        loadStatus.update { LoadStatus.Loading }
        loadJob = scope.launch {
            try {
                val clients = clientRepository.getClients(trainerId)
                    .sortedWith(compareBy({ it.id !in initiallySelected }, { it.name.lowercase() }))
                selected.update { initiallySelected.filterTo(mutableSetOf()) { id -> clients.any { it.id == id } } }
                loadStatus.update { LoadStatus.Loaded(clients) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading clients of trainer $trainerId failed" }
                loadStatus.update { LoadStatus.Failed(e.toUserMessage()) }
            }
        }
    }

    fun differsFrom(clientIds: Collection<String>): Boolean = selected.value != clientIds.toSet()

    fun toggle(clientId: String) {
        selected.update { if (clientId in it) it - clientId else it + clientId }
    }

    fun toggleAll() {
        val allIds = loadedClients().map { it.id }.toSet()
        selected.update { if (it == allIds) emptySet() else allIds }
    }

    private fun loadedClients(): List<Client> = when (val status = loadStatus.value) {
        is LoadStatus.Loaded -> status.clients
        LoadStatus.Loading, is LoadStatus.Failed -> emptyList()
    }
}

private sealed interface LoadStatus {
    data object Loading : LoadStatus
    data class Failed(val message: StringResource) : LoadStatus
    data class Loaded(val clients: List<Client>) : LoadStatus
}

private fun toUiState(status: LoadStatus, selected: Set<String>): ClientAccessUiState = when (status) {
    LoadStatus.Loading -> ClientAccessUiState.Loading
    is LoadStatus.Failed -> ClientAccessUiState.LoadError(status.message)
    is LoadStatus.Loaded -> ClientAccessUiState.ShowContent(status.clients.map { ClientOption.from(it, selected = it.id in selected) })
}