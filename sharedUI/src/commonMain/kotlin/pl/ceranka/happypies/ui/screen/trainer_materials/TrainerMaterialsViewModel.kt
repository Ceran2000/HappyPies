package pl.ceranka.happypies.ui.screen.trainer_materials

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.map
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
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.accountOrNull
import pl.ceranka.happypies.data.material.MaterialRepository

@OptIn(ExperimentalCoroutinesApi::class)
class TrainerMaterialsViewModel(
    private val materialRepository: MaterialRepository,
    accountRepository: AccountRepository
) : ViewModel() {

    val materials: Flow<PagingData<MaterialListItem>> = accountRepository.state
        .mapNotNull { it.accountOrNull }
        .distinctUntilChangedBy { it.uid }
        .flatMapLatest { trainer -> materialRepository.trainerMaterials(trainer.uid) }
        .map { page -> page.map { MaterialListItem.from(it) } }
        .cachedIn(viewModelScope)

    private val _offlineMessages = Channel<Unit>(capacity = 1)
    val offlineMessages: Flow<Unit> = _offlineMessages.receiveAsFlow()

    init {
        materialRepository.cachedReloads
            .onEach { _offlineMessages.send(Unit) }
            .launchIn(viewModelScope)
    }
}