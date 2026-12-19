package pl.ceranka.happypies.ui.screen.client_profile

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_profile_dog_name_required
import happypies.sharedui.generated.resources.error_unavailable
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.data.client.Dog
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.fakes.FakeAccountRepository
import pl.ceranka.happypies.fakes.FakeClientRepository
import pl.ceranka.happypies.fakes.anna
import pl.ceranka.happypies.fakes.eventsOf
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class ClientProfileViewModelTest {

    private val accounts = FakeAccountRepository(AccountState.SignedIn(Account(anna.id, anna.email, anna.name, UserRole.CLIENT)))
    private val clients = FakeClientRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun createViewModel() = ClientProfileViewModel(clients, accounts, anna.id)

    private val ClientProfileViewModel.content: ClientProfileUiState.ShowContent
        get() = assertIs<ClientProfileUiState.ShowContent>(uiState.value)

    private fun DogRow.type(name: String, breed: String) {
        nameState.setTextAndPlaceCursorAtEnd(name)
        breedState.setTextAndPlaceCursorAtEnd(breed)
    }

    @Test
    fun savesTheTrimmedDogsWithoutEmptyRowsAndClosesTheScreen() = runTest {
        val viewModel = createViewModel()
        val closes = eventsOf(viewModel.closeScreen)

        viewModel.onAddDogClick()
        viewModel.onAddDogClick()
        viewModel.content.dogRows[1].type("  Rex ", " mieszaniec ")
        viewModel.onSaveClick()

        assertEquals(listOf(listOf(Dog("Bala", "border collie"), Dog("Rex", "mieszaniec"))), clients.updatedDogs)
        assertEquals(listOf(Unit), closes)
    }

    @Test
    fun loadErrorShowsTheMessageAndRetryLoadsTheClient() = runTest {
        clients.error = DataException.Unavailable("offline")
        val viewModel = createViewModel()

        assertEquals(ClientProfileUiState.Error(Res.string.error_unavailable), viewModel.uiState.value)

        clients.error = null
        viewModel.onRetryClick()

        assertEquals(anna.name, viewModel.content.name)
        assertEquals(listOf("Bala"), viewModel.content.dogRows.map { it.nameState.text.toString() })
    }

    @Test
    fun saveButtonIsEnabledOnlyWhenTheDogsDiffer() = runTest {
        val viewModel = createViewModel()
        assertFalse(viewModel.content.saveButtonEnabled)

        viewModel.onAddDogClick()
        assertFalse(viewModel.content.saveButtonEnabled)

        val bala = viewModel.content.dogRows[0]
        bala.type("Balbina", "border collie")
        assertTrue(viewModel.content.saveButtonEnabled)

        bala.type("Bala", "border collie")
        assertFalse(viewModel.content.saveButtonEnabled)

        viewModel.onRemoveDogClick(bala.key)
        assertTrue(viewModel.content.saveButtonEnabled)
    }

    @Test
    fun dogWithBreedButNoNameShowsTheErrorAndIsNotSaved() = runTest {
        val viewModel = createViewModel()

        viewModel.onAddDogClick()
        viewModel.content.dogRows[1].type(" ", "beagle")
        viewModel.onSaveClick()

        val content = viewModel.content
        assertNull(content.nameErrorMessage(content.dogRows[0]))
        assertEquals(Res.string.client_profile_dog_name_required, content.nameErrorMessage(content.dogRows[1]))
        assertTrue(clients.updatedDogs.isEmpty())
    }

    @Test
    fun failedSaveKeepsTheFormAndShowsTheError() = runTest {
        clients.updateDogsError = DataException.Unavailable("offline")
        val viewModel = createViewModel()
        val closes = eventsOf(viewModel.closeScreen)
        val messages = eventsOf(viewModel.snackbarMessages)

        viewModel.content.dogRows[0].type("Balbina", "border collie")
        viewModel.onSaveClick()

        assertEquals(listOf(Res.string.error_unavailable), messages)
        assertTrue(viewModel.content.saveButtonEnabled)
        assertEquals("Balbina", viewModel.content.dogRows[0].nameState.text.toString())
        assertTrue(closes.isEmpty())
    }

    @Test
    fun deletingTheAccountAsksForConfirmationAndCanBeDismissed() = runTest {
        val viewModel = createViewModel()

        viewModel.onDeleteAccountClick()
        assertEquals(DeleteAccountDialogUiState(AccountDeletionStatus.CONFIRMING), viewModel.deleteAccountDialogState.value)

        viewModel.onDeleteAccountDismiss()
        assertEquals(DeleteAccountDialogUiState.INITIAL, viewModel.deleteAccountDialogState.value)
        assertEquals(0, accounts.accountDeletions)
    }

    @Test
    fun confirmedAccountDeletionDeletesTheOwnAccountAndKeepsTheProgressUntilSignOut() = runTest {
        val gate = CompletableDeferred<Unit>()
        accounts.deleteAccountGate = gate
        val viewModel = createViewModel()

        viewModel.onDeleteAccountClick()
        viewModel.onDeleteAccountConfirmClick()
        assertEquals(DeleteAccountDialogUiState(AccountDeletionStatus.DELETING), viewModel.deleteAccountDialogState.value)

        gate.complete(Unit)
        assertEquals(1, accounts.accountDeletions)
        assertEquals(DeleteAccountDialogUiState(AccountDeletionStatus.DELETING), viewModel.deleteAccountDialogState.value)
    }

    @Test
    fun failedAccountDeletionClosesTheDialogAndShowsTheError() = runTest {
        accounts.deleteAccountError = DataException.Unavailable("offline")
        val viewModel = createViewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        viewModel.onDeleteAccountClick()
        viewModel.onDeleteAccountConfirmClick()

        assertEquals(DeleteAccountDialogUiState.INITIAL, viewModel.deleteAccountDialogState.value)
        assertEquals(listOf(Res.string.error_unavailable), messages)
    }
}