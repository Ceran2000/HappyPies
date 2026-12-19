package pl.ceranka.happypies.ui.screen.client_home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import co.touchlab.kermit.Logger
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.paging_offline_stale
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.client.ClientRepository
import pl.ceranka.happypies.data.report.ReportRepository
import pl.ceranka.happypies.data.trainer.TrainerRepository
import pl.ceranka.happypies.ui.feature.report.ReportListItem
import pl.ceranka.happypies.ui.feature.report.reportListItems
import pl.ceranka.happypies.ui.screen.client_profile.AccountDeletionStatus
import pl.ceranka.happypies.ui.screen.client_profile.DeleteAccountDialogUiState
import pl.ceranka.happypies.ui.util.toUserMessage

@OptIn(ExperimentalCoroutinesApi::class)
class ClientHomeViewModel(
    private val accountRepository: AccountRepository,
    private val clientRepository: ClientRepository,
    private val trainerRepository: TrainerRepository,
    private val reportRepository: ReportRepository,
    private val clientId: String,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault()
) : ViewModel() {

    private val log = Logger.withTag("ClientHome")

    private val retries = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val uiState: StateFlow<ClientHomeUiState> = retries
        .onStart { emit(Unit) }
        .flatMapLatest { load() }
        .stateIn(viewModelScope, SharingStarted.Lazily, ClientHomeUiState.Loading)

    private fun load(): Flow<ClientHomeUiState> =
        flow<ClientHomeUiState> {
            val client = clientRepository.getClient(clientId)
            emit(ClientHomeUiState.ShowContent(client, trainerRepository.getTrainer(client.trainerId)))
        }
            .onStart { emit(ClientHomeUiState.Loading) }
            .catch { e ->
                log.e(e) { "Loading the home of client $clientId failed" }
                emit(ClientHomeUiState.Error(e.toUserMessage()))
            }

    val reports: Flow<PagingData<ReportListItem>> = uiState
        .filterIsInstance<ClientHomeUiState.ShowContent>()
        .distinctUntilChanged()
        .flatMapLatest { content ->
            reportRepository.reportListItems(content.client, content.trainer, timeZone)
        }
        .cachedIn(viewModelScope)

    private val _deleteAccountDialogState = MutableStateFlow(DeleteAccountDialogUiState.INITIAL)
    val deleteAccountDialogState: StateFlow<DeleteAccountDialogUiState> = _deleteAccountDialogState.asStateFlow()

    private val _snackbarMessages = Channel<StringResource>(capacity = 1)
    val snackbarMessages: Flow<StringResource> = _snackbarMessages.receiveAsFlow()

    fun onRetry() {
        retries.tryEmit(Unit)
    }

    fun onDeleteAccountClick() {
        _deleteAccountDialogState.update { DeleteAccountDialogUiState(AccountDeletionStatus.CONFIRMING) }
    }

    fun onDeleteAccountDismiss() {
        _deleteAccountDialogState.update { DeleteAccountDialogUiState.INITIAL }
    }

    fun onDeleteAccountConfirmClick() {
        _deleteAccountDialogState.update { DeleteAccountDialogUiState(AccountDeletionStatus.DELETING) }
        viewModelScope.launch {
            try {
                accountRepository.deleteAccount()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Deleting the account of client $clientId failed" }
                _deleteAccountDialogState.update { DeleteAccountDialogUiState.INITIAL }
                _snackbarMessages.send(e.toUserMessage())
            }
        }
    }

    init {
        reportRepository.cachedReloads
            .onEach { _snackbarMessages.send(Res.string.paging_offline_stale) }
            .launchIn(viewModelScope)
    }
}