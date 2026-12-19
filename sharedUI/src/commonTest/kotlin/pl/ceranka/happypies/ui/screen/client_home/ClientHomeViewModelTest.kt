package pl.ceranka.happypies.ui.screen.client_home

import androidx.paging.testing.asSnapshot
import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.error_unavailable
import happypies.sharedui.generated.resources.paging_offline_stale
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.account.Account
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.data.report.ReportEntry
import pl.ceranka.happypies.data.user.UserRole
import pl.ceranka.happypies.fakes.FakeAccountRepository
import pl.ceranka.happypies.fakes.FakeClientRepository
import pl.ceranka.happypies.fakes.FakeReportRepository
import pl.ceranka.happypies.fakes.FakeTrainerRepository
import pl.ceranka.happypies.fakes.anna
import pl.ceranka.happypies.fakes.annasTrainer
import pl.ceranka.happypies.fakes.eventsOf
import pl.ceranka.happypies.fakes.report
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.ui.feature.report.ReportListItem
import pl.ceranka.happypies.ui.screen.client_profile.AccountDeletionStatus
import pl.ceranka.happypies.ui.screen.client_profile.DeleteAccountDialogUiState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

@OptIn(ExperimentalCoroutinesApi::class)
class ClientHomeViewModelTest {

    private val accounts = FakeAccountRepository(AccountState.SignedIn(Account(anna.id, anna.email, anna.name, UserRole.CLIENT)))
    private val clients = FakeClientRepository()
    private val trainers = FakeTrainerRepository()
    private val reports = FakeReportRepository()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.createViewModel() = ClientHomeViewModel(accounts, clients, trainers, reports, anna.id, TimeZone.UTC).also { viewModel ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    @Test
    fun showsTheHeaderAndTheReportsWithRealNames() = runTest {
        reports.reports = listOf(
            ReportEntry.Readable(report("r1", createdAt = 1_791_830_400_000)),
            ReportEntry.Readable(report("r2", createdAt = 1_791_191_100_000, authorId = trainer.uid, authorRole = UserRole.TRAINER)),
            ReportEntry.Unreadable("r3")
        )

        val viewModel = createViewModel()

        val state = assertIs<ClientHomeUiState.ShowContent>(viewModel.uiState.value)
        assertEquals("Anna", state.firstName)
        assertEquals(listOf("Bala"), state.dogNames)
        assertEquals("AK", state.initials)
        assertEquals(
            listOf(
                ReportListItem.Readable("r1", "Raport r1", "12.10.2026", "Anna Kowalska", hasComment = false),
                ReportListItem.Readable("r2", "Raport r2", "05.10.2026", "Jan Trener", hasComment = false),
                ReportListItem.Unreadable("r3")
            ),
            viewModel.reports.asSnapshot()
        )
    }

    @Test
    fun trainerErrorShowsTheMessageAndRetryLoadsAgain() = runTest {
        trainers.error = DataException.Unavailable("offline")
        val viewModel = createViewModel()
        assertEquals(ClientHomeUiState.Error(Res.string.error_unavailable), viewModel.uiState.value)

        trainers.error = null
        reports.reports = listOf(ReportEntry.Readable(report("r1")))
        viewModel.onRetry()

        assertEquals(ClientHomeUiState.ShowContent(anna, annasTrainer), viewModel.uiState.value)
        assertEquals(listOf("r1"), viewModel.reports.asSnapshot().map { it.id })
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

    @Test
    fun cachedReloadShowsTheOfflineMessage() = runTest {
        val viewModel = createViewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        reports.cachedReloads.emit(Unit)

        assertEquals(listOf(Res.string.paging_offline_stale), messages)
    }
}