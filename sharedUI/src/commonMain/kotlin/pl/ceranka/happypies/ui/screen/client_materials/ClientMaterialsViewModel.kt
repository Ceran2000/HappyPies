package pl.ceranka.happypies.ui.screen.client_materials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.paging_offline_stale
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.material.MaterialRepository

@OptIn(ExperimentalCoroutinesApi::class)
class ClientMaterialsViewModel(
    private val materialRepository: MaterialRepository,
    accountRepository: AccountRepository
) : ViewModel() {

    val materials: Flow<PagingData<ClientMaterialListItem>> = accountRepository.state
        .mapNotNull { it.accountOrNull }
        .distinctUntilChangedBy { it.uid }
        .flatMapLatest { client -> materialRepository.clientMaterials(client.uid) }
        .map { page -> page.map { ClientMaterialListItem.from(it) } }
        .cachedIn(viewModelScope)

    private val _snackbarMessages = Channel<StringResource>(capacity = 1)
    val snackbarMessages: Flow<StringResource> = _snackbarMessages.receiveAsFlow()

    init {
        materialRepository.cachedReloads
            .onEach { _snackbarMessages.send(Res.string.paging_offline_stale) }
            .launchIn(viewModelScope)
    }
}