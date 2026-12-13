package pl.ceranka.happypies

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.data.account.AccountState
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.navigation.entries.clientEntries
import pl.ceranka.happypies.navigation.entries.reportEntries
import pl.ceranka.happypies.navigation.entries.signedOutEntries
import pl.ceranka.happypies.navigation.entries.trainerEntries
import pl.ceranka.happypies.navigation.requiredBackStack
import pl.ceranka.happypies.navigation.routeSavedStateConfiguration
import pl.ceranka.happypies.ui.common.AccountUnavailableScreen
import pl.ceranka.happypies.ui.common.EventEffect
import pl.ceranka.happypies.ui.common.toUserMessage
import pl.ceranka.happypies.ui.theme.HappyPiesTheme

@Composable
fun App() {
    val viewModel = koinViewModel<AppViewModel>()

    HappyPiesTheme {
        // Restored after process death; kept as long as the account allows it.
        val backStack = rememberNavBackStack(routeSavedStateConfiguration, Route.Login)
        val accountState by viewModel.accountState.collectAsStateWithLifecycle()

        // Navigation follows the account: signing in and out (also outside the app) moves the back stack.
        val requiredStack = requiredBackStack(accountState, backStack)
        LaunchedEffect(requiredStack) {
            requiredStack?.let {
                backStack.clear()
                backStack.addAll(it)
            }
        }

        EventEffect(viewModel.linkRoutes) { route ->
            backStack.clear()
            backStack.addAll(listOf(Route.Login, route))
        }

        Surface(color = MaterialTheme.colorScheme.background, modifier = Modifier.fillMaxSize()) {
            Box(modifier = Modifier.safeDrawingPadding()) {
                val state = accountState
                when {
                    state is AccountState.Unavailable -> AccountUnavailableScreen(
                        message = stringResource(state.error.toUserMessage()),
                        onRetry = viewModel::onRetryClick,
                        onLogout = viewModel::onLogoutClick
                    )
                    state == AccountState.Loading || requiredStack != null -> LoadingScreen()
                    else -> AppNavDisplay(
                        backStack = backStack,
                        onLogout = viewModel::onLogoutClick
                    )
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

@Composable
private fun AppNavDisplay(
    backStack: NavBackStack<NavKey>,
    onLogout: () -> Unit
) {
    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator(),
        ),
        transitionSpec = {
            (slideInHorizontally { it } + fadeIn()) togetherWith (slideOutHorizontally { -it / 4 } + fadeOut())
        },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { popTransition() },
        entryProvider = entryProvider {
            signedOutEntries(backStack)
            trainerEntries(backStack, onLogout)
            clientEntries(backStack, onLogout)
            reportEntries(backStack)
        }
    )
}

private fun popTransition(): ContentTransform =
    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith (slideOutHorizontally { it } + fadeOut())