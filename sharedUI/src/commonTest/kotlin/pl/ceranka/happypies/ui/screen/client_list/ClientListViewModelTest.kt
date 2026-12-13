package pl.ceranka.happypies.ui.screen.client_list

import happypies.sharedui.generated.resources.Res
import happypies.sharedui.generated.resources.client_list_client_deleted
import happypies.sharedui.generated.resources.client_list_invitation_cancelled
import happypies.sharedui.generated.resources.client_list_invitation_resent
import happypies.sharedui.generated.resources.client_list_invitation_sent
import happypies.sharedui.generated.resources.error_unavailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.TimeZone
import pl.ceranka.happypies.core.DataException
import pl.ceranka.happypies.data.invitation.InvitationChange
import pl.ceranka.happypies.fakes.FakeClientRepository
import pl.ceranka.happypies.fakes.FakeInvitationRepository
import pl.ceranka.happypies.fakes.accountOf
import pl.ceranka.happypies.fakes.anna
import pl.ceranka.happypies.fakes.eventsOf
import pl.ceranka.happypies.fakes.ewasInvitation
import pl.ceranka.happypies.fakes.trainer
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class ClientListViewModelTest {

    private val clients = FakeClientRepository()
    private val invitations = FakeInvitationRepository()
    private var now = ewasInvitation.expiresAt - 1
    private val clock = object : Clock {
        override fun now() = Instant.fromEpochMilliseconds(now)
    }

    private val ewasItem = InvitationItem(ewasInvitation.id, ewasInvitation.name, ewasInvitation.email, "15.01.2027", isExpired = false)

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(signedIn: Boolean = true) =
        ClientListViewModel(clients, invitations, accountOf(if (signedIn) trainer else null), clock, TimeZone.UTC)

    @Test
    fun loadsTheSignedInTrainersClientsAndInvitations() {
        val viewModel = viewModel()

        assertEquals(
            ClientListUiState.Success(listOf(anna), listOf(ewasItem), trainer.name, isRefreshing = false),
            viewModel.uiState.value
        )
        assertEquals(listOf(trainer.uid), clients.requestedTrainers)
        assertEquals(listOf(trainer.uid), invitations.requestedTrainers)
    }

    @Test
    fun marksAnInvitationPastItsExpiryAsExpired() {
        now = ewasInvitation.expiresAt

        val viewModel = viewModel()

        assertEquals(listOf(ewasItem.copy(isExpired = true)), (viewModel.uiState.value as ClientListUiState.Success).invitations)
    }

    @Test
    fun showsTheErrorMessage() {
        invitations.error = DataException.Unavailable("offline")

        val viewModel = viewModel()

        assertEquals(ClientListUiState.Error(Res.string.error_unavailable), viewModel.uiState.value)
    }

    @Test
    fun waitsWhileNobodyIsSignedIn() {
        val viewModel = viewModel(signedIn = false)

        assertEquals(ClientListUiState.Loading, viewModel.uiState.value)
        assertEquals(emptyList(), clients.requestedTrainers)
    }

    @Test
    fun reloadsOnRefresh() {
        val viewModel = viewModel()
        invitations.invitations = emptyList()

        viewModel.onRefresh()

        assertEquals(emptyList(), (viewModel.uiState.value as ClientListUiState.Success).invitations)
        assertEquals(2, clients.requestedTrainers.size)
    }

    @Test
    fun reloadsWhenInvitationsChange() {
        val viewModel = viewModel()
        invitations.invitations = emptyList()

        invitations.changes.tryEmit(InvitationChange.CANCELLED)

        assertEquals(emptyList(), (viewModel.uiState.value as ClientListUiState.Success).invitations)
    }

    @Test
    fun reloadsAndShowsASnackbarAfterAClientIsDeleted() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        clients.clientDeletions.tryEmit(Unit)

        assertEquals(listOf(trainer.uid, trainer.uid), clients.requestedTrainers)
        assertEquals(listOf(Res.string.client_list_client_deleted), messages)
        assertFalse(viewModel.scrollToInvitations.value)
    }

    @Test
    fun showsASnackbarAndScrollsToInvitationsAfterAnInvitationIsSent() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        invitations.changes.tryEmit(InvitationChange.INVITED)

        assertEquals(listOf(Res.string.client_list_invitation_sent), messages)
        assertTrue(viewModel.scrollToInvitations.value)
    }

    @Test
    fun doesNotScrollAfterAResendOrCancel() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        invitations.changes.tryEmit(InvitationChange.RESENT)
        invitations.changes.tryEmit(InvitationChange.CANCELLED)

        assertEquals(emptyList(), messages)
        assertFalse(viewModel.scrollToInvitations.value)
    }

    @Test
    fun clearsTheScrollRequestOnceScrolled() {
        val viewModel = viewModel()
        invitations.changes.tryEmit(InvitationChange.INVITED)

        viewModel.onScrolledToInvitations()

        assertFalse(viewModel.scrollToInvitations.value)
    }

    @Test
    fun keepsTheListAndShowsASnackbarWhenARefreshFails() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)
        clients.error = DataException.Unavailable("offline")

        viewModel.onRefresh()

        assertEquals(
            ClientListUiState.Success(listOf(anna), listOf(ewasItem), trainer.name, isRefreshing = false),
            viewModel.uiState.value
        )
        assertEquals(listOf(Res.string.error_unavailable), messages)
    }

    @Test
    fun resendsTheInvitation() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        viewModel.onResendInvitationClick(ewasInvitation.id)

        assertEquals(listOf(ewasInvitation.id), invitations.resent)
        assertEquals(listOf(Res.string.client_list_invitation_resent), messages)
    }

    @Test
    fun cancelsTheInvitation() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)

        viewModel.onCancelInvitationClick(ewasInvitation.id)

        assertEquals(listOf(ewasInvitation.id), invitations.cancelled)
        assertEquals(listOf(Res.string.client_list_invitation_cancelled), messages)
    }

    @Test
    fun showsTheErrorWhenAnInvitationActionFails() = runTest {
        val viewModel = viewModel()
        val messages = eventsOf(viewModel.snackbarMessages)
        invitations.actionError = DataException.Unavailable("offline")

        viewModel.onCancelInvitationClick(ewasInvitation.id)

        assertEquals(listOf(Res.string.error_unavailable), messages)
    }

    @Test
    fun keepsASnackbarMessageUntilTheScreenCollectsIt() = runTest {
        val viewModel = viewModel()
        viewModel.onResendInvitationClick(ewasInvitation.id)

        val messages = eventsOf(viewModel.snackbarMessages)

        assertEquals(listOf(Res.string.client_list_invitation_resent), messages)
    }
}