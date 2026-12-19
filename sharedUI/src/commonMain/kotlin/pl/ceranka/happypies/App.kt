package pl.ceranka.happypies

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.ui.screen.account_unavailable.AccountUnavailableScreen
import pl.ceranka.happypies.ui.theme.HappyPiesTheme
import pl.ceranka.happypies.ui.util.toUserMessage

@Composable
fun App() {
    val viewModel = koinViewModel<AppViewModel>()

    HappyPiesTheme {
        val accountState by viewModel.accountState.collectAsStateWithLifecycle()

        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.safeDrawingPadding()) {
                when (val state = accountState) {
                    is AccountState.Unavailable -> AccountUnavailableScreen(
                        message = stringResource(state.error.toUserMessage()),
                        onRetry = viewModel::onRetryClick,
                        onLogout = viewModel::onLogoutClick
                    )
                    AccountState.Loading -> LoadingScreen()
                    is AccountState.SignedOut -> SignedOutNavigation()
                    is AccountState.SignedIn -> key(state.account.uid) {
                        SignedInNavigation(account = state.account, onLogout = viewModel::onLogoutClick)
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingScreen() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
    }
}