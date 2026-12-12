package pl.ceranka.happypies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import pl.ceranka.happypies.data.account.AccountRepository
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.data.invitation.InvitationCode
import pl.ceranka.happypies.firebase.auth.AuthManager
import pl.ceranka.happypies.firebase.auth.PasswordResetCode
import pl.ceranka.happypies.infrastructure.app_links.AppLink
import pl.ceranka.happypies.infrastructure.app_links.AppLinks
import pl.ceranka.happypies.navigation.Route

class AppViewModel(
    private val accountRepository: AccountRepository,
    private val authManager: AuthManager,
    appLinks: AppLinks
) : ViewModel() {

    private val log = Logger.withTag("App")

    val accountState: StateFlow<AccountState> = accountRepository.state

    private val _linkRoutes = Channel<Route.SignedOut>(capacity = 1)
    val linkRoutes: Flow<Route.SignedOut> = _linkRoutes.receiveAsFlow()

    fun onRetryClick() {
        accountRepository.retry()
    }

    fun onLogoutClick() {
        viewModelScope.launch {
            try {
                authManager.signOut()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                log.e(e) { "Sign-out failed" }
            }
        }
    }

    // Only a signed-out user opens a link; while the account loads, the link waits for the outcome.
    private suspend fun sendLinkRoute(link: AppLink) {
        val route = routeOf(link) ?: return
        val settledState = accountRepository.state.first { it != AccountState.Loading }
        if (settledState !is AccountState.SignedOut) return
        _linkRoutes.send(route)
    }

    init {
        appLinks.links
            .onEach { sendLinkRoute(it) }
            .launchIn(viewModelScope)
    }
}

private fun routeOf(link: AppLink): Route.SignedOut? =
    InvitationCode.fromLinkPath(link.path)?.let { Route.AcceptInvitation(it) }
        ?: PasswordResetCode.fromLink(link.path, link.parameters)?.let { Route.ResetPassword(it) }