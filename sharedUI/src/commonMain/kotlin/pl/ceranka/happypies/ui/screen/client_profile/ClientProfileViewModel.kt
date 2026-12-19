package pl.ceranka.happypies.ui.screen.client_profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.client.ClientRepository
import pl.ceranka.happypies.data.client.Dog
import pl.ceranka.happypies.ui.screen.client_profile.ClientProfileUiState.Error
import pl.ceranka.happypies.ui.screen.client_profile.ClientProfileUiState.Loading
import pl.ceranka.happypies.ui.screen.client_profile.ClientProfileUiState.ShowContent
import pl.ceranka.happypies.ui.util.toUserMessage

class ClientProfileViewModel(
    private val clientRepository: ClientRepository,
    private val accountRepository: AccountRepository,
    private val clientId: String
) : ViewModel() {

    private val log = Logger.withTag("ClientProfile")

    private var nextRowKey = 0L

    private val _uiState = MutableStateFlow<ClientProfileUiState>(Loading)
    val uiState: StateFlow<ClientProfileUiState> = _uiState.asStateFlow()

    private val _deleteAccountDialogState = MutableStateFlow(DeleteAccountDialogUiState.INITIAL)
    val deleteAccountDialogState: StateFlow<DeleteAccountDialogUiState> = _deleteAccountDialogState.asStateFlow()

    private val _closeScreen = Channel<Unit>(capacity = 1)
    val closeScreen: Flow<Unit> = _closeScreen.receiveAsFlow()

    private val _snackbarMessages = Channel<StringResource>(capacity = 1)
    val snackbarMessages: Flow<StringResource> = _snackbarMessages.receiveAsFlow()

    fun onAddDogClick() {
        updateContent { it.copy(dogRows = it.dogRows + newRow(name = "", breed = "")) }
    }

    fun onRemoveDogClick(key: Long) {
        updateContent { content -> content.copy(dogRows = content.dogRows.filterNot { it.key == key }) }
    }

    fun onSaveClick() {
        updateContent { it.copy(showValidationErrors = true) }
        val content = when (val state = _uiState.value) {
            is ShowContent -> state
            Loading, is Error -> return
        }
        if (content.dogRows.any { it.missingName }) return
        saveDogs(content.dogRows.toDogs())
    }

    fun onRetryClick() {
        loadClient()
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

    private fun saveDogs(dogs: List<Dog>) {
        updateContent { it.copy(isSaving = true) }
        viewModelScope.launch {
            try {
                clientRepository.updateDogs(clientId, dogs)
                _closeScreen.send(Unit)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Saving the dogs of client $clientId failed" }
                updateContent { it.copy(isSaving = false) }
                _snackbarMessages.send(e.toUserMessage())
            }
        }
    }

    private fun loadClient() {
        _uiState.update { Loading }
        viewModelScope.launch {
            try {
                val client = clientRepository.getClient(clientId)
                _uiState.update {
                    ShowContent(
                        client = client,
                        dogRows = client.dogs.map { newRow(it.name, it.breed) },
                        isSaving = false,
                        showValidationErrors = false
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Loading the profile of client $clientId failed" }
                _uiState.update { Error(e.toUserMessage()) }
            }
        }
    }

    private fun updateContent(transform: (ShowContent) -> ShowContent) {
        _uiState.update { state ->
            when (state) {
                is ShowContent -> transform(state)
                Loading, is Error -> state
            }
        }
    }

    private fun newRow(name: String, breed: String) = DogRow(nextRowKey++, initialName = name, initialBreed = breed)

    init {
        loadClient()
    }
}