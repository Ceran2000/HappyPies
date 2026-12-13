package pl.ceranka.happypies

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import org.koin.compose.viewmodel.koinViewModel
import pl.ceranka.happypies.navigation.Route
import pl.ceranka.happypies.navigation.entries.signedOutEntries
import pl.ceranka.happypies.navigation.popTransition
import pl.ceranka.happypies.navigation.pushTransition
import pl.ceranka.happypies.navigation.routeSavedStateConfiguration
import pl.ceranka.happypies.ui.common.EventEffect

@Composable
fun SignedOutNavigation() {
    // Not inside a nav entry, so this is the same AppViewModel instance as in App.
    val viewModel = koinViewModel<AppViewModel>()
    val backStack = rememberNavBackStack(routeSavedStateConfiguration, Route.Login)

    EventEffect(viewModel.linkRoutes) { route ->
        backStack.clear()
        backStack.addAll(listOf(Route.Login, route))
    }

    NavDisplay(
        backStack = backStack,
        entryDecorators = listOf(
            rememberSaveableStateHolderNavEntryDecorator(),
            rememberViewModelStoreNavEntryDecorator()
        ),
        transitionSpec = { pushTransition() },
        popTransitionSpec = { popTransition() },
        predictivePopTransitionSpec = { popTransition() },
        entryProvider = entryProvider { signedOutEntries(backStack) }
    )
}