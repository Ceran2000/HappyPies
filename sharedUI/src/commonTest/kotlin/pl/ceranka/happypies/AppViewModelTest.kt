package pl.ceranka.happypies

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.plus
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.fakes.FakeAccountRepository
import pl.ceranka.happypies.fakes.FakeAuthManager
import pl.ceranka.happypies.fakes.trainer
import pl.ceranka.happypies.infrastructure.app_links.AppLinks
import pl.ceranka.happypies.navigation.Route
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModelTest {

    private val appLinks = AppLinks()
    private val authManager = FakeAuthManager()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(account: FakeAccountRepository) = AppViewModel(account, authManager, appLinks)

    private fun TestScope.linkRoutesOf(viewModel: AppViewModel): List<Route.SignedOut> {
        val routes = mutableListOf<Route.SignedOut>()
        viewModel.linkRoutes
            .onEach { routes.add(it) }
            .launchIn(backgroundScope + UnconfinedTestDispatcher(testScheduler))
        return routes
    }

    @Test
    fun retriesLoadingTheAccount() {
        val account = FakeAccountRepository(AccountState.Loading)

        viewModel(account).onRetryClick()

        assertEquals(1, account.retries)
    }

    @Test
    fun signsOut() {
        viewModel(FakeAccountRepository(AccountState.SignedIn(trainer))).onLogoutClick()

        assertEquals(1, authManager.signOuts)
    }

    @Test
    fun sendsTheInvitationRouteToASignedOutUser() = runTest {
        val routes = linkRoutesOf(viewModel(FakeAccountRepository(AccountState.SignedOut())))

        appLinks.open(INVITATION_PATH, emptyMap())

        assertEquals(listOf(Route.AcceptInvitation(CODE)), routes)
    }

    @Test
    fun sendsTheRouteOnceTheLoadingAccountTurnsOutSignedOut() = runTest {
        val account = FakeAccountRepository(AccountState.Loading)
        val routes = linkRoutesOf(viewModel(account))
        appLinks.open(INVITATION_PATH, emptyMap())

        account.state.value = AccountState.SignedOut()

        assertEquals(listOf(Route.AcceptInvitation(CODE)), routes)
    }

    @Test
    fun dropsTheLinkWhenTheLoadingAccountTurnsOutSignedIn() = runTest {
        val account = FakeAccountRepository(AccountState.Loading)
        val routes = linkRoutesOf(viewModel(account))
        appLinks.open(INVITATION_PATH, emptyMap())

        account.state.value = AccountState.SignedIn(trainer)
        account.state.value = AccountState.SignedOut()

        assertEquals(emptyList(), routes)
    }

    @Test
    fun dropsTheLinkWhenTheAccountIsUnavailable() = runTest {
        val account = FakeAccountRepository(AccountState.Unavailable(Exception("offline")))
        val routes = linkRoutesOf(viewModel(account))
        appLinks.open(INVITATION_PATH, emptyMap())

        account.state.value = AccountState.SignedOut()

        assertEquals(emptyList(), routes)
    }

    @Test
    fun ignoresALinkOpenedWhileSignedIn() = runTest {
        val account = FakeAccountRepository(AccountState.SignedIn(trainer))
        val routes = linkRoutesOf(viewModel(account))
        appLinks.open(INVITATION_PATH, emptyMap())

        account.state.value = AccountState.SignedOut()

        assertEquals(emptyList(), routes)
    }

    @Test
    fun ignoresAPathWithoutACode() = runTest {
        val routes = linkRoutesOf(viewModel(FakeAccountRepository(AccountState.SignedOut())))

        appLinks.open("/i/ABC", emptyMap())

        assertEquals(emptyList(), routes)
    }

    @Test
    fun keepsALinkOpenedBeforeTheViewModelExists() = runTest {
        appLinks.open(INVITATION_PATH, emptyMap())
        val viewModel = viewModel(FakeAccountRepository(AccountState.SignedOut()))

        val routes = linkRoutesOf(viewModel)

        assertEquals(listOf(Route.AcceptInvitation(CODE)), routes)
    }

    @Test
    fun keepsTheRouteUntilTheUiCollectsIt() = runTest {
        val viewModel = viewModel(FakeAccountRepository(AccountState.SignedOut()))
        appLinks.open(INVITATION_PATH, emptyMap())

        val routes = linkRoutesOf(viewModel)

        assertEquals(listOf(Route.AcceptInvitation(CODE)), routes)
    }

    @Test
    fun sendsThePasswordResetRouteToASignedOutUser() = runTest {
        val routes = linkRoutesOf(viewModel(FakeAccountRepository(AccountState.SignedOut())))

        appLinks.open(RESET_PATH, resetParameters)

        assertEquals(listOf(Route.ResetPassword(RESET_CODE)), routes)
    }

    @Test
    fun ignoresAnotherFirebaseAction() = runTest {
        val routes = linkRoutesOf(viewModel(FakeAccountRepository(AccountState.SignedOut())))

        appLinks.open(RESET_PATH, resetParameters + ("mode" to "verifyEmail"))

        assertEquals(emptyList(), routes)
    }

    private companion object {
        const val CODE = "ABCD2345"
        const val INVITATION_PATH = "/i/$CODE"
        const val RESET_CODE = "oob-code-123"
        const val RESET_PATH = "/__/auth/action"
        val resetParameters = mapOf("mode" to "resetPassword", "oobCode" to RESET_CODE)
    }
}